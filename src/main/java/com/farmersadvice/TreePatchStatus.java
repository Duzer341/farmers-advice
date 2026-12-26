package com.farmersadvice;

import java.time.Instant;

/** Interprets RuneLite Time Tracking's last observation; estimates do not prove a tree survived. */
final class TreePatchStatus
{
    enum State { UNKNOWN, EMPTY, WEEDS, GROWING, MAY_BE_READY, READY, CHECKED, DISEASED, DEAD }
    final State state;
    final String crop;
    final long observedAt;
    final long estimateAt;
    final int value;

    private TreePatchStatus(State state, String crop, long observedAt, long estimateAt)
    {
        this(state, crop, observedAt, estimateAt, -1);
    }

    private TreePatchStatus(State state, String crop, long observedAt, long estimateAt, int value)
    {
        this.state = state; this.crop = crop; this.observedAt = observedAt; this.estimateAt = estimateAt; this.value = value;
    }

    static TreePatchStatus read(String stored, long now, boolean estimateAllowed)
    {
        return read(stored, now, estimateAllowed, null);
    }

    static TreePatchStatus read(String stored, long now, boolean estimateAllowed, TreePatchStatus previous)
    {
        if (stored == null) return unknown();
        String[] parts = stored.split(":", -1);
        if (parts.length != 2) return unknown();
        try
        {
            int value = Integer.parseInt(parts[0]);
            long observed = Long.parseLong(parts[1]);
            if (observed <= 0 || observed > now + 30) return unknown();
            if (value >= 0 && value <= 2) return new TreePatchStatus(State.WEEDS, "", observed, 0);
            if (value == 3) return new TreePatchStatus(State.EMPTY, "", observed, 0);
            if ((value >= 4 && value <= 7) || (value >= 63 && value <= 72) || (value >= 78 && value <= 79)
                || (value >= 87 && value <= 88) || (value >= 98 && value <= 99)
                || (value >= 111 && value <= 112) || (value >= 126 && value <= 136)
                || (value >= 142 && value <= 143) || (value >= 151 && value <= 152)
                || (value >= 162 && value <= 163) || (value >= 175 && value <= 176)
                || (value >= 190 && value <= 191) || (value >= 198 && value <= 255))
                return new TreePatchStatus(State.WEEDS, "", observed, 0);
            for (TreeKind kind : TreeKind.values())
            {
                if (value >= kind.start && value < kind.ready)
                {
                    if (!estimateAllowed) return new TreePatchStatus(State.GROWING, kind.label, observed, 0);
                    long eta = observed + (long) (kind.ready - value) * 40 * 60;
                    // RuneLite periodically refreshes the timestamp even if the stage did not change.
                    if (previous != null && previous.value == value && previous.estimateAt > 0)
                        eta = Math.min(eta, previous.estimateAt);
                    return new TreePatchStatus(now >= eta ? State.MAY_BE_READY : State.GROWING, kind.label, observed, eta, value);
                }
                if (value == kind.ready) return new TreePatchStatus(State.READY, kind.label, observed, 0);
                if (value == kind.ready + 1 || value == kind.ready + 2)
                    return new TreePatchStatus(State.CHECKED, kind.label, observed, 0);
                if ((value >= kind.diseaseStart && value <= kind.diseaseEnd) || value == kind.diseaseEnd + 2)
                    return new TreePatchStatus(State.DISEASED, kind.label, observed, 0);
                if ((value >= kind.deadStart && value <= kind.deadEnd) || value == kind.deadEnd + 2)
                    return new TreePatchStatus(State.DEAD, kind.label, observed, 0);
            }
            if (value >= 192 && value <= 197) return new TreePatchStatus(State.CHECKED, "Willow", observed, 0);
            return unknown();
        }
        catch (NumberFormatException ex) { return unknown(); }
    }

    static TreePatchStatus unknown() { return new TreePatchStatus(State.UNKNOWN, "", 0, 0); }

    String display(long now)
    {
        if (state == State.UNKNOWN) return "Unknown — visit with Time Tracking enabled";
        String age = age(now - observedAt);
        switch (state)
        {
            case EMPTY: return "Empty (last seen " + age + ")";
            case WEEDS: return "Weeds (last seen " + age + ")";
            case READY: return crop + " ready for health check (last seen " + age + ")";
            case CHECKED: return crop + " checked / needs clearing (last seen " + age + ")";
            case DISEASED: return crop + " diseased (last seen " + age + ")";
            case DEAD: return crop + " dead (last seen " + age + ")";
            case MAY_BE_READY: return crop + " may be ready — check it (last seen " + age + ")";
            case GROWING:
                return crop + " growing" + (estimateAt > 0 ? "; may be ready in up to " + duration(estimateAt - now) : "") + " (last seen " + age + ")";
            default: return "Unknown";
        }
    }

    private static String age(long seconds) { return duration(Math.max(0, seconds)) + " ago"; }
    private static String duration(long seconds)
    {
        long minutes = Math.max(1, (Math.max(0, seconds) + 59) / 60);
        if (minutes < 60) return minutes + "m";
        if (minutes < 1440) return (minutes / 60) + "h " + (minutes % 60) + "m";
        return (minutes / 1440) + "d " + ((minutes % 1440) / 60) + "h";
    }

    // Tree transmit values and locations are based on RuneLite's BSD-licensed Time Tracking plugin.
    private enum TreeKind
    {
        OAK("Oak", 8, 12, 73, 75, 137, 139), WILLOW("Willow", 15, 21, 80, 84, 144, 148),
        MAPLE("Maple", 24, 32, 89, 95, 153, 159), YEW("Yew", 35, 45, 100, 108, 164, 172),
        MAGIC("Magic", 48, 60, 113, 123, 177, 187);
        final String label; final int start, ready, diseaseStart, diseaseEnd, deadStart, deadEnd;
        TreeKind(String label, int start, int ready, int diseaseStart, int diseaseEnd, int deadStart, int deadEnd)
        {
            this.label = label; this.start = start; this.ready = ready; this.diseaseStart = diseaseStart;
            this.diseaseEnd = diseaseEnd; this.deadStart = deadStart; this.deadEnd = deadEnd;
        }
    }
}
