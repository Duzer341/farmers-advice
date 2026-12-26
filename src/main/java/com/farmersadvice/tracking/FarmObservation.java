package com.farmersadvice.tracking;

/** Public read-only view of the Time Tracking decoder's last transmitted patch value. */
public final class FarmObservation
{
    public enum State { UNKNOWN, EMPTY, WEEDS, GROWING, MAY_BE_READY, MATURE, READY, DISEASED, DEAD, OTHER }
    public final State state;
    public final String crop;
    public final long observedAt, estimateAt;
    public final int value;
    private FarmObservation(State state, String crop, long observedAt, long estimateAt, int value)
    { this.state = state; this.crop = crop; this.observedAt = observedAt; this.estimateAt = estimateAt; this.value = value; }
    public static FarmObservation read(PatchImplementation type, String raw, long now, boolean estimates, FarmObservation previous)
    {
        if (raw == null) return unknown();
        String[] parts = raw.split(":", -1);
        if (parts.length != 2) return unknown();
        try
        {
            int value = Integer.parseInt(parts[0]);
            long observedAt = Long.parseLong(parts[1]);
            if (observedAt <= 0 || observedAt > now + 30) return unknown();
            PatchState patch = type.forVarbitValue(value);
            if (patch == null) return unknown();
            Produce produce = patch.getProduce();
            if (produce == Produce.WEEDS)
                return new FarmObservation(patch.getStage() == 0 ? State.EMPTY : State.WEEDS, "", observedAt, 0, value);
            String crop = produce.getName();
            if (type == PatchImplementation.ANIMA && (value == 16 || value == 25 || value == 34))
                return new FarmObservation(State.DEAD, crop, observedAt, 0, value);
            CropState state = patch.getCropState();
            if (state == CropState.DISEASED) return new FarmObservation(State.DISEASED, crop, observedAt, 0, value);
            if (state == CropState.DEAD) return new FarmObservation(State.DEAD, crop, observedAt, 0, value);
            if (state == CropState.HARVESTABLE) return new FarmObservation(State.READY, crop, observedAt, 0, value);
            if (state != CropState.GROWING) return new FarmObservation(State.OTHER, crop, observedAt, 0, value);
            boolean tree = type == PatchImplementation.FRUIT_TREE || type == PatchImplementation.HARDWOOD_TREE
                || type == PatchImplementation.CALQUAT || type == PatchImplementation.CELASTRUS
                || type == PatchImplementation.REDWOOD || type == PatchImplementation.SPIRIT_TREE
                || type == PatchImplementation.CRYSTAL_TREE || type == PatchImplementation.TREE;
            if (tree && patch.getStage() >= patch.getStages() - 1)
                return new FarmObservation(State.MATURE, crop, observedAt, 0, value);
            // Anima plant stages describe its entire life cycle, not a harvest-ready transition.
            if (!estimates || type == PatchImplementation.ANIMA || patch.getTickRate() <= 0)
                return new FarmObservation(State.GROWING, crop, observedAt, 0, value);
            int remaining = Math.max(0, patch.getStages() - 1 - patch.getStage());
            long eta = observedAt + (long) remaining * patch.getTickRate() * 60;
            if (previous != null && previous.value == value && previous.estimateAt > 0)
                eta = Math.min(eta, previous.estimateAt);
            return new FarmObservation(now >= eta ? State.MAY_BE_READY : State.GROWING, crop, observedAt, eta, value);
        }
        catch (NumberFormatException e) { return unknown(); }
    }
    public static FarmObservation unknown() { return new FarmObservation(State.UNKNOWN, "", 0, 0, -1); }
    public String display(long now)
    {
        if (state == State.UNKNOWN) return "Unknown — visit with Time Tracking enabled";
        String age = duration(Math.max(0, now - observedAt)) + " ago";
        switch (state)
        {
            case EMPTY: return "Empty (last seen " + age + ")";
            case WEEDS: return "Weeds (last seen " + age + ")";
            case GROWING: return crop + " growing" + (estimateAt > 0 ? "; up to " + duration(estimateAt - now) : "") + " (last seen " + age + ")";
            case MAY_BE_READY: return crop + " may be ready — check it (last seen " + age + ")";
            case MATURE: return crop + " mature — inspect (last seen " + age + ")";
            case READY: return crop + " harvestable / mature (last seen " + age + ")";
            case DISEASED: return crop + " diseased (last seen " + age + ")";
            case DEAD: return crop + " dead (last seen " + age + ")";
            default: return crop + " — check patch (last seen " + age + ")";
        }
    }
    private static String duration(long seconds)
    {
        long minutes = Math.max(1, (Math.max(0, seconds) + 59) / 60);
        if (minutes < 60) return minutes + "m";
        if (minutes < 1440) return (minutes / 60) + "h " + (minutes % 60) + "m";
        return (minutes / 1440) + "d " + ((minutes % 1440) / 60) + "h";
    }
}
