package dev.sighmonk.testkit;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import java.util.ArrayDeque;
import java.util.concurrent.atomic.AtomicLong;
import net.neoforged.neoforge.client.event.ClientChatReceivedEvent;

/** Keeps the last chat lines the client received so an agent can poll command output. */
final class TestkitChatLog {
    private static final int MAX_MESSAGES = 200;
    private static final ArrayDeque<Entry> MESSAGES = new ArrayDeque<>();
    private static final AtomicLong NEXT_INDEX = new AtomicLong(1);

    static void onChatReceived(ClientChatReceivedEvent event) {
        String text = event.getMessage().getString();
        synchronized (MESSAGES) {
            MESSAGES.addLast(new Entry(NEXT_INDEX.getAndIncrement(), text, event.isSystem()));
            while (MESSAGES.size() > MAX_MESSAGES) {
                MESSAGES.removeFirst();
            }
        }
    }

    static JsonObject snapshot(long since) {
        JsonArray messages = new JsonArray();
        long last = 0;
        synchronized (MESSAGES) {
            for (Entry entry : MESSAGES) {
                if (entry.index <= since) {
                    continue;
                }
                JsonObject json = new JsonObject();
                json.addProperty("index", entry.index);
                json.addProperty("text", entry.text);
                json.addProperty("system", entry.system);
                messages.add(json);
                last = entry.index;
            }
        }
        JsonObject result = new JsonObject();
        result.addProperty("ok", true);
        result.add("messages", messages);
        result.addProperty("last", last);
        return result;
    }

    private record Entry(long index, String text, boolean system) {
    }

    private TestkitChatLog() {
    }
}
