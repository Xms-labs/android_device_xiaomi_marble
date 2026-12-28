#!/vendor/bin/sh
#
# SPDX-FileCopyrightText: 2026 Gustyx-Power
# SPDX-License-Identifier: Apache-2.0
#
# HenshinOS Performance & Memory Policy Handler for Poco F5 (marble / SM7475).
# Reads persist.vendor.henshin.* properties written by Settings (system_app)
# and applies safe, hardware-accurate WALT, core_ctl, uclamp, le9uo, and
# zRAM multi-comp idle policies without touching thermal protection or
# hardcoding max frequencies.

ACTION="${1:-apply}"

write_val() {
    local path="$1"
    local val="$2"
    if [ -w "$path" ]; then
        echo "$val" > "$path" 2>/dev/null || true
    fi
}

apply_profile() {
    local mode="$1"
    case "$mode" in
        0) # Battery Saver
            write_val /sys/devices/system/cpu/cpu4/core_ctl/min_cpus 1
            write_val /sys/devices/system/cpu/cpu4/core_ctl/offline_delay_ms 200
            write_val /sys/devices/system/cpu/cpu4/core_ctl/busy_up_thres 70
            write_val /sys/devices/system/cpu/cpu4/core_ctl/busy_down_thres 40
            write_val /sys/devices/system/cpu/cpu7/core_ctl/min_cpus 0
            write_val /sys/devices/system/cpu/cpu7/core_ctl/offline_delay_ms 200
            write_val /sys/devices/system/cpu/cpu7/core_ctl/busy_up_thres 75
            write_val /sys/devices/system/cpu/cpu7/core_ctl/busy_down_thres 45
            write_val /proc/sys/walt/sched_downmigrate "85 90"
            write_val /proc/sys/walt/sched_upmigrate "95 98"
            write_val /proc/sys/walt/sched_group_downmigrate 95
            write_val /proc/sys/walt/sched_group_upmigrate 105
            write_val /proc/sys/walt/input_boost/input_boost_ms 60
            write_val /dev/cpuctl/top-app/cpu.uclamp.min 0.00
            write_val /dev/cpuctl/foreground/cpu.uclamp.min 0.00
            ;;
        2) # Performance (Boost)
            # SM7475 has 3 Gold cores (cpu4..6) and 1 Prime core (cpu7).
            write_val /sys/devices/system/cpu/cpu4/core_ctl/min_cpus 3
            write_val /sys/devices/system/cpu/cpu4/core_ctl/offline_delay_ms 2000
            write_val /sys/devices/system/cpu/cpu4/core_ctl/busy_up_thres 50
            write_val /sys/devices/system/cpu/cpu4/core_ctl/busy_down_thres 25
            write_val /sys/devices/system/cpu/cpu7/core_ctl/min_cpus 1
            write_val /sys/devices/system/cpu/cpu7/core_ctl/offline_delay_ms 4000
            write_val /sys/devices/system/cpu/cpu7/core_ctl/busy_up_thres 45
            write_val /sys/devices/system/cpu/cpu7/core_ctl/busy_down_thres 20
            write_val /proc/sys/walt/sched_downmigrate "65 70"
            write_val /proc/sys/walt/sched_upmigrate "75 80"
            write_val /proc/sys/walt/sched_group_downmigrate 75
            write_val /proc/sys/walt/sched_group_upmigrate 90
            write_val /proc/sys/walt/input_boost/input_boost_ms 140
            write_val /dev/cpuctl/top-app/cpu.uclamp.min 10.00
            write_val /dev/cpuctl/foreground/cpu.uclamp.min 5.00
            ;;
        *) # Balanced (1, default matches init.kernel.post_boot-cape.sh)
            write_val /sys/devices/system/cpu/cpu4/core_ctl/min_cpus 3
            write_val /sys/devices/system/cpu/cpu4/core_ctl/offline_delay_ms 1000
            write_val /sys/devices/system/cpu/cpu4/core_ctl/busy_up_thres 60
            write_val /sys/devices/system/cpu/cpu4/core_ctl/busy_down_thres 30
            write_val /sys/devices/system/cpu/cpu7/core_ctl/min_cpus 1
            write_val /sys/devices/system/cpu/cpu7/core_ctl/offline_delay_ms 2000
            write_val /sys/devices/system/cpu/cpu7/core_ctl/busy_up_thres 60
            write_val /sys/devices/system/cpu/cpu7/core_ctl/busy_down_thres 30
            write_val /proc/sys/walt/sched_downmigrate "75 80"
            write_val /proc/sys/walt/sched_upmigrate "85 90"
            write_val /proc/sys/walt/sched_group_downmigrate 85
            write_val /proc/sys/walt/sched_group_upmigrate 100
            write_val /proc/sys/walt/input_boost/input_boost_ms 100
            write_val /dev/cpuctl/top-app/cpu.uclamp.min 0.00
            write_val /dev/cpuctl/foreground/cpu.uclamp.min 0.00
            ;;
    esac
}

apply_memory_guard() {
    local enabled="$1"
    if [ "$enabled" = "0" ]; then
        write_val /proc/sys/vm/workingset_protection 0
    else
        write_val /proc/sys/vm/workingset_protection 1
    fi
}

arm_zram_idle() {
    local enabled="$1"
    if [ "$enabled" != "0" ] && [ -w /sys/block/zram0/idle ]; then
        echo all > /sys/block/zram0/idle 2>/dev/null || true
    fi
}

recompress_zram_idle() {
    local mode="$1"
    local enabled="$2"

    # Skip during Boost mode or when disabled to avoid competing with heavy loads.
    if [ "$enabled" = "0" ] || [ "$mode" = "2" ]; then
        setprop vendor.henshin.perf.idle_recompress 0
        return 0
    fi

    if [ -r /sys/block/zram0/mm_stat ] && [ -w /sys/block/zram0/recompress ]; then
        read orig_bytes _ < /sys/block/zram0/mm_stat
        # Recompress only when at least 64 MiB is stored in zRAM.
        if [ -n "$orig_bytes" ] && [ "$orig_bytes" -gt 67108864 ] 2>/dev/null; then
            echo "type=idle" > /sys/block/zram0/recompress 2>/dev/null || true
        fi
        # Re-arm idle tracking for the next idle window.
        if [ -w /sys/block/zram0/idle ]; then
            echo all > /sys/block/zram0/idle 2>/dev/null || true
        fi
    fi

    setprop vendor.henshin.perf.idle_recompress 0
}

PERF_MODE="$(getprop persist.vendor.henshin.perf.mode)"
[ -z "$PERF_MODE" ] && PERF_MODE=1

MEM_GUARD="$(getprop persist.vendor.henshin.perf.memory_guard)"
[ -z "$MEM_GUARD" ] && MEM_GUARD=1

IDLE_ZRAM="$(getprop persist.vendor.henshin.perf.idle_zram)"
[ -z "$IDLE_ZRAM" ] && IDLE_ZRAM=1

case "$ACTION" in
    recompress)
        recompress_zram_idle "$PERF_MODE" "$IDLE_ZRAM"
        ;;
    *)
        apply_profile "$PERF_MODE"
        apply_memory_guard "$MEM_GUARD"
        arm_zram_idle "$IDLE_ZRAM"
        ;;
esac
