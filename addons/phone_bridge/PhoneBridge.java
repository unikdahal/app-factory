package com.inkfernstudio.bridge;

import android.app.Activity;
import android.content.Context;
import android.media.AudioManager;
import android.os.Build;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.provider.Settings;
import android.view.MotionEvent;
import android.view.View;

import org.godotengine.godot.Godot;
import org.godotengine.godot.GodotRenderView;
import org.godotengine.godot.plugin.GodotPlugin;
import org.godotengine.godot.plugin.UsedByGodot;

/**
 * The four things the game needs from the phone and the engine does not give:
 * the exact time of each touch, short clean vibrations, whether other music plays, and the
 * person's settings for text size and animation. No permission beyond VIBRATE, nothing leaves the phone.
 */
public class PhoneBridge extends GodotPlugin {
	private static final int KEEP = 512;
	private final double[] samples = new double[KEEP * 4];
	private int count = 0;

	public PhoneBridge(Godot godot) {
		super(godot);
	}

	@Override
	public String getPluginName() {
		return "PhoneBridge";
	}

	@Override
	public void onGodotSetupCompleted() {
		runOnUiThread(() -> {
			GodotRenderView render = getGodot().getRenderView();
			if (render == null) {
				return;
			}
			View view = render.getView();
			view.setOnTouchListener((v, event) -> {
				remember(event);
				return false; // the engine still gets the touch
			});
		});
	}

	private synchronized void put(int action, double timeMs, float x, float y) {
		if (count >= KEEP) {
			return;
		}
		int at = count * 4;
		samples[at] = action;
		samples[at + 1] = timeMs;
		samples[at + 2] = x;
		samples[at + 3] = y;
		count++;
	}

	/** Only the first finger counts. 0 down, 1 up, 2 move, 3 cancelled. */
	private void remember(MotionEvent event) {
		int action = event.getActionMasked();
		int index = event.getActionIndex();
		if (action == MotionEvent.ACTION_POINTER_DOWN || action == MotionEvent.ACTION_POINTER_UP) {
			if (event.getPointerId(index) != 0) {
				return;
			}
			action = action == MotionEvent.ACTION_POINTER_DOWN ? MotionEvent.ACTION_DOWN : MotionEvent.ACTION_UP;
		}
		int first = event.findPointerIndex(0);
		if (first < 0 || action > MotionEvent.ACTION_CANCEL) {
			return;
		}
		if (action == MotionEvent.ACTION_MOVE) {
			// The phone collects several samples between two frames. All of them are kept.
			for (int h = 0; h < event.getHistorySize(); h++) {
				put(2, event.getHistoricalEventTime(h), event.getHistoricalX(first, h), event.getHistoricalY(first, h));
			}
		}
		put(action, event.getEventTime(), event.getX(first), event.getY(first));
	}

	/** All touches since the last call: action, time in ms, x, y, one after the other. */
	@UsedByGodot
	public synchronized double[] takeTouches() {
		double[] out = new double[count * 4];
		System.arraycopy(samples, 0, out, 0, out.length);
		count = 0;
		return out;
	}

	/** The clock that the touch times use, in ms with parts. */
	@UsedByGodot
	public double clockMs() {
		return SystemClock.elapsedRealtimeNanos() / 1e6 - (SystemClock.elapsedRealtime() - SystemClock.uptimeMillis());
	}

	/** 0 light tick, 1 click, 2 heavy click. Falls back to a short pulse on old phones. */
	@UsedByGodot
	public void tick(int strength) {
		Activity activity = getActivity();
		if (activity == null) {
			return;
		}
		Vibrator vibrator = (Vibrator) activity.getSystemService(Context.VIBRATOR_SERVICE);
		if (vibrator == null || !vibrator.hasVibrator()) {
			return;
		}
		if (Build.VERSION.SDK_INT >= 29) {
			int effect = strength <= 0 ? VibrationEffect.EFFECT_TICK
				: strength == 1 ? VibrationEffect.EFFECT_CLICK : VibrationEffect.EFFECT_HEAVY_CLICK;
			vibrator.vibrate(VibrationEffect.createPredefined(effect));
		} else if (Build.VERSION.SDK_INT >= 26) {
			vibrator.vibrate(VibrationEffect.createOneShot(strength <= 0 ? 10 : strength == 1 ? 16 : 28, VibrationEffect.DEFAULT_AMPLITUDE));
		} else {
			vibrator.vibrate(strength <= 0 ? 12 : strength == 1 ? 18 : 30);
		}
	}

	/** One long, soft vibration that fades. */
	@UsedByGodot
	public void soften() {
		Activity activity = getActivity();
		if (activity == null) {
			return;
		}
		Vibrator vibrator = (Vibrator) activity.getSystemService(Context.VIBRATOR_SERVICE);
		if (vibrator == null || !vibrator.hasVibrator()) {
			return;
		}
		if (Build.VERSION.SDK_INT >= 26 && vibrator.hasAmplitudeControl()) {
			vibrator.vibrate(VibrationEffect.createWaveform(new long[] { 60, 80, 100, 120 }, new int[] { 110, 80, 50, 25 }, -1));
		} else {
			vibrator.vibrate(120);
		}
	}

	@UsedByGodot
	public boolean otherMusicPlays() {
		Activity activity = getActivity();
		if (activity == null) {
			return false;
		}
		AudioManager audio = (AudioManager) activity.getSystemService(Context.AUDIO_SERVICE);
		return audio != null && audio.isMusicActive();
	}

	@UsedByGodot
	public double textScale() {
		Activity activity = getActivity();
		return activity == null ? 1.0 : activity.getResources().getConfiguration().fontScale;
	}

	/** True when the person has turned animations off for the whole phone. */
	@UsedByGodot
	public boolean calmMotion() {
		Activity activity = getActivity();
		return activity != null
			&& Settings.Global.getFloat(activity.getContentResolver(), Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f;
	}
}
