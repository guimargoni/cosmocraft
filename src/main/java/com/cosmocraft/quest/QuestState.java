package com.cosmocraft.quest;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import net.minecraft.nbt.CompoundTag;

/** Quest progress of one player: active quests (current objective and count), finished quests and the tracked one. */
public class QuestState {
    private final Runnable onChange;
    /** Active quest id -> index of the current objective. */
    private final Map<String, Integer> stage = new LinkedHashMap<>();
    /** Active quest id -> progress of the current objective (kills...). */
    private final Map<String, Integer> progress = new LinkedHashMap<>();
    private final Set<String> done = new HashSet<>();
    private String tracked = "";

    public QuestState(Runnable onChange) {
        this.onChange = onChange;
    }

    public Set<String> active() {
        return stage.keySet();
    }

    public boolean isActive(String id) {
        return stage.containsKey(id);
    }

    public boolean isDone(String id) {
        return done.contains(id);
    }

    public Set<String> done() {
        return done;
    }

    public int stage(String id) {
        return stage.getOrDefault(id, 0);
    }

    public int progress(String id) {
        return progress.getOrDefault(id, 0);
    }

    public String tracked() {
        return tracked;
    }

    public void setTracked(String id) {
        tracked = id == null ? "" : id;
        onChange.run();
    }

    /** Development: forget a quest so it can be played again. */
    public void restartForTest(String id) {
        done.remove(id);
        stage.remove(id);
        progress.remove(id);
    }

    public void start(String id) {
        stage.put(id, 0);
        progress.put(id, 0);
        if (tracked.isEmpty() || !stage.containsKey(tracked)) {
            tracked = id;
        }
        onChange.run();
    }

    void setStage(String id, int value) {
        stage.put(id, value);
        progress.put(id, 0);
        onChange.run();
    }

    void setProgress(String id, int value) {
        progress.put(id, value);
        onChange.run();
    }

    public void finish(String id) {
        stage.remove(id);
        progress.remove(id);
        done.add(id);
        if (tracked.equals(id)) {
            // back to the story first, then any other side quest
            tracked = stage.keySet().stream().filter(q -> Quests.get(q) != null && Quests.get(q).act() >= 0).findFirst()
                    .orElse(stage.isEmpty() ? "" : stage.keySet().iterator().next());
        }
        onChange.run();
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        CompoundTag activeTag = new CompoundTag();
        stage.forEach((id, s) -> {
            CompoundTag q = new CompoundTag();
            q.putInt("stage", s);
            q.putInt("progress", progress.getOrDefault(id, 0));
            activeTag.put(id, q);
        });
        tag.put("active", activeTag);
        CompoundTag doneTag = new CompoundTag();
        done.forEach(id -> doneTag.putBoolean(id, true));
        tag.put("done", doneTag);
        tag.putString("tracked", tracked);
        return tag;
    }

    public void load(CompoundTag tag) {
        stage.clear();
        progress.clear();
        done.clear();
        CompoundTag activeTag = tag.getCompound("active");
        for (String id : activeTag.getAllKeys()) {
            CompoundTag q = activeTag.getCompound(id);
            stage.put(id, q.getInt("stage"));
            progress.put(id, q.getInt("progress"));
        }
        done.addAll(tag.getCompound("done").getAllKeys());
        tracked = tag.getString("tracked");
    }
}
