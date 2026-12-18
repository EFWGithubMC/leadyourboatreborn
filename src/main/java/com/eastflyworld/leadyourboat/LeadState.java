package com.eastflyworld.leadyourboat;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class LeadState {
    private static final Map<Integer, UUID> LEASHES = new HashMap<Integer, UUID>();

    public static void set(int boatEntityId, UUID holder)
    {
        if (holder == null)
        {
            LEASHES.remove(boatEntityId);
        }
        else
        {
            LEASHES.put(boatEntityId, holder);
        }
    }

    public static UUID get(int boatEntityId)
    {
        return LEASHES.get(boatEntityId);
    }

    public static boolean isEmpty()
    {
        return LEASHES.isEmpty();
    }

    public static void clear()
    {
        LEASHES.clear();
    }
}
