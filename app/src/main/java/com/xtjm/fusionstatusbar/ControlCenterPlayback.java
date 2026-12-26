package com.xtjm.fusionstatusbar;

import android.content.Context;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

/** The panel owns this subscription only while its music tile is attached. */
final class ControlCenterPlayback implements AutoCloseable {
    private final Handler main = new Handler(Looper.getMainLooper());
    private final Consumer<Boolean> fold;
    private final List<MediaController> controllers = new ArrayList<>();
    private final MediaSessionManager.OnActiveSessionsChangedListener changed = this::replace;
    private final MediaController.Callback playback = new MediaController.Callback() {
        @Override public void onPlaybackStateChanged(PlaybackState state) { evaluate(); }
        @Override public void onSessionDestroyed() { reload(); }
    };
    private final Runnable paused = this::collapse;
    private MediaSessionManager sessions;

    ControlCenterPlayback(Consumer<Boolean> fold) { this.fold = fold; }

    void start(Context context) {
        if (sessions != null) return;
        try {
            sessions = context.getSystemService(MediaSessionManager.class);
            if (sessions == null) return;
            sessions.addOnActiveSessionsChangedListener(changed, null, main);
            reload();
        } catch (RuntimeException error) { unavailable(error); }
    }

    private void reload() {
        if (sessions == null) return;
        try { replace(sessions.getActiveSessions(null)); }
        catch (RuntimeException error) { unavailable(error); }
    }

    private void replace(List<MediaController> next) {
        if (sessions == null) return;
        releaseControllers();
        try {
            if (next != null) for (MediaController controller : next) {
                controller.registerCallback(playback, main);
                controllers.add(controller);
            }
            evaluate();
        } catch (RuntimeException error) { unavailable(error); }
    }

    static boolean playing(int state) {
        return switch (state) {
            case PlaybackState.STATE_PLAYING, PlaybackState.STATE_BUFFERING, PlaybackState.STATE_CONNECTING,
                    PlaybackState.STATE_FAST_FORWARDING, PlaybackState.STATE_REWINDING,
                    PlaybackState.STATE_SKIPPING_TO_NEXT, PlaybackState.STATE_SKIPPING_TO_PREVIOUS,
                    PlaybackState.STATE_SKIPPING_TO_QUEUE_ITEM -> true;
            default -> false;
        };
    }

    private void evaluate() {
        if (sessions == null) return;
        main.removeCallbacks(paused);
        try {
            for (MediaController controller : controllers) {
                PlaybackState state = controller.getPlaybackState();
                if (state != null && playing(state.getState())) {
                    fold.accept(false);
                    return;
                }
            }
            // During a track or player handoff the active list can be empty for one callback.
            main.postDelayed(paused, 250L);
        } catch (RuntimeException error) { unavailable(error); }
    }

    private void collapse() {
        if (sessions != null) fold.accept(true);
    }

    private void unavailable(RuntimeException error) {
        ModuleLog.w(FusionModule.TAG, "control-center playback state unavailable", error);
        close();
        fold.accept(false);
    }

    private void releaseControllers() {
        for (MediaController controller : controllers) RuntimeCleanup.run("media state callback",
                () -> controller.unregisterCallback(playback));
        controllers.clear();
    }

    @Override public void close() {
        main.removeCallbacks(paused);
        MediaSessionManager active = sessions;
        sessions = null;
        if (active != null) RuntimeCleanup.run("active sessions callback",
                () -> active.removeOnActiveSessionsChangedListener(changed));
        releaseControllers();
    }
}
