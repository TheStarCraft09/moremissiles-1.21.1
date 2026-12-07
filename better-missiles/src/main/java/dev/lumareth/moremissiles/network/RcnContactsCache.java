package dev.lumareth.moremissiles.network;

import net.minecraft.core.BlockPos;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Client side: the latest contacts received for each Radar Control Node. Entries that stop being refreshed (the
 * helmet was unbound, the node lost its radar) count as gone after {@link #STALE_TICKS}.
 */
public final class RcnContactsCache {
    // The server refreshes every 5 ticks; allow a few missed updates before dropping the contacts
    private static final long STALE_TICKS = 20;

    private record Entry(List<RcnContactsPayload.Contact> contacts, long receivedAt) {}

    private static final Map<BlockPos, Entry> CONTACTS = new HashMap<>();

    private RcnContactsCache() {}

    static void update(BlockPos node, List<RcnContactsPayload.Contact> contacts, long gameTime) {
        CONTACTS.put(node.immutable(), new Entry(List.copyOf(contacts), gameTime));
    }

    public static List<RcnContactsPayload.Contact> get(BlockPos node, long gameTime) {
        Entry entry = CONTACTS.get(node);
        if (entry == null || gameTime - entry.receivedAt() > STALE_TICKS || gameTime < entry.receivedAt()) {
            return List.of();
        }
        return entry.contacts();
    }
}
