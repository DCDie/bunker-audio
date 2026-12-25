package com.bunker.audio;

import android.app.Activity;
import android.media.MediaDataSource;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.speech.tts.TextToSpeech;
import android.speech.tts.UtteranceProgressListener;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.ListView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.util.Locale;

import javax.crypto.Cipher;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public class MainActivity extends Activity {

    private String[] names, texts, raws;
    private MediaPlayer player;
    private int current = -1;
    private final Handler handler = new Handler();
    private BaseAdapter adapter;
    private SeekBar seek;
    private TextToSpeech tts;
    private boolean ttsReady;
    private int request; // bumped on every tap, close and destroy: older synthesis results are stale
    private int pending = -1; // card being synthesized

    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (player == null) return;
            if (!seek.isPressed()) showPosition(player.getCurrentPosition());
            if (player.isPlaying()) handler.postDelayed(this, 500);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        names = getResources().getStringArray(R.array.card_names);
        texts = getResources().getStringArray(R.array.card_texts);
        raws = getResources().getStringArray(R.array.card_raws);
        seek = findViewById(R.id.seek);

        adapter = new BaseAdapter() {
            @Override public int getCount() { return names.length; }
            @Override public Object getItem(int i) { return names[i]; }
            @Override public long getItemId(int i) { return i; }
            @Override public View getView(int i, View row, ViewGroup parent) {
                if (row == null) {
                    row = getLayoutInflater().inflate(R.layout.row, parent, false);
                    row.findViewById(R.id.thumb).setClipToOutline(true);
                }
                ((ImageView) row.findViewById(R.id.thumb)).setImageResource(art("thumb", i));
                ((TextView) row.findViewById(R.id.number)).setText(number(i));
                ((TextView) row.findViewById(R.id.name)).setText(title(i));
                ((TextView) row.findViewById(R.id.preview)).setText(texts[i]);
                ((ImageView) row.findViewById(R.id.icon)).setImageResource(
                        i == current && player.isPlaying() ? R.drawable.ic_equalizer : R.drawable.ic_play);
                row.setActivated(i == current);
                return row;
            }
        };
        findViewById(R.id.card_box).setClipToOutline(true);
        ListView list = findViewById(R.id.list);
        list.setAdapter(adapter);
        list.setOnItemClickListener((parent, view, i, id) -> {
            showCard(i);
            if (i != current && i != pending) start(i);
        });

        findViewById(R.id.back).setOnClickListener(v -> showList());
        findViewById(R.id.track).setOnClickListener(v -> showCard(current));
        findViewById(R.id.close).setOnClickListener(v -> {
            release();
            update();
        });
        findViewById(R.id.play).setOnClickListener(v -> {
            if (player.isPlaying()) player.pause();
            else player.start();
            update();
        });
        seek.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (fromUser && player != null) {
                    player.seekTo(progress);
                    showPosition(progress);
                }
            }
            @Override public void onStartTrackingTouch(SeekBar sb) {}
            @Override public void onStopTrackingTouch(SeekBar sb) {}
        });
    }

    /** Names look like "КАТАСТРОФА 01 — Ядерная война". */
    private String band(int i) { return names[i].split("—", 2)[0].trim(); }
    private String title(int i) { return names[i].split("—", 2)[1].trim(); }
    private String number(int i) { return band(i).replaceAll("\\D", ""); }

    private int art(String prefix, int i) {
        String name = String.format("%s_%03d", prefix, Integer.parseInt(number(i)));
        return getResources().getIdentifier(name, "drawable", getPackageName());
    }

    private void showCard(int i) {
        ((TextView) findViewById(R.id.card_title)).setText(getString(R.string.card_title, number(i)));
        ((ImageView) findViewById(R.id.card_art)).setImageResource(art("art", i));
        ((TextView) findViewById(R.id.card_name)).setText(title(i));
        ((TextView) findViewById(R.id.card_text)).setText(texts[i]);
        findViewById(R.id.card).scrollTo(0, 0);
        setCardVisible(true);
    }

    private void showList() { setCardVisible(false); }

    private void setCardVisible(boolean card) {
        findViewById(R.id.card).setVisibility(card ? View.VISIBLE : View.INVISIBLE);
        findViewById(R.id.list).setVisibility(card ? View.INVISIBLE : View.VISIBLE);
        findViewById(R.id.card_header).setVisibility(card ? View.VISIBLE : View.GONE);
        findViewById(R.id.list_header).setVisibility(card ? View.GONE : View.VISIBLE);
    }

    private void start(int i) {
        release();
        int resId = getResources().getIdentifier(raws[i], "raw", getPackageName());
        if (resId != 0) {
            play(i, open(resId, Integer.parseInt(raws[i].substring(4)))); // "dis_NNN"
        } else {
            update();
            speak(i);
        }
    }

    /** Recordings ship encrypted (see build.sh) and are decrypted in memory only. Null on failure. */
    private MediaPlayer open(int resId, int number) {
        MediaPlayer mp = new MediaPlayer();
        try (InputStream in = getResources().openRawResource(resId)) {
            ByteArrayOutputStream packed = new ByteArrayOutputStream();
            byte[] buffer = new byte[65536];
            for (int n; (n = in.read(buffer)) != -1; ) packed.write(buffer, 0, n);
            byte[] iv = new byte[16]; // card number in the high bytes, the CTR block counter in the low ones
            iv[0] = (byte) (number >> 8);
            iv[1] = (byte) number;
            Cipher cipher = Cipher.getInstance("AES/CTR/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE, new SecretKeySpec(AudioKey.key(), "AES"), new IvParameterSpec(iv));
            byte[] audio = cipher.doFinal(packed.toByteArray());
            mp.setDataSource(new MediaDataSource() {
                @Override public int readAt(long position, byte[] out, int offset, int size) {
                    if (position >= audio.length) return -1;
                    int n = (int) Math.min(size, audio.length - position);
                    System.arraycopy(audio, (int) position, out, offset, n);
                    return n;
                }
                @Override public long getSize() { return audio.length; }
                @Override public void close() {}
            });
            mp.prepare();
            return mp;
        } catch (Exception e) {
            mp.release();
            return null;
        }
    }

    private void play(int i, MediaPlayer ready) {
        player = ready;
        if (player == null) {
            toast(R.string.play_error);
        } else {
            current = i;
            player.setOnCompletionListener(mp -> {
                mp.seekTo(0);
                update();
                showPosition(0);
            });
            seek.setMax(player.getDuration());
            ((TextView) findViewById(R.id.track)).setText(number(i) + " · " + title(i));
            ((TextView) findViewById(R.id.total)).setText(time(player.getDuration()));
            player.start();
        }
        update();
    }

    /** No recording: the phone's own Russian voice reads the card into a file, then it plays as usual. */
    private void speak(int i) {
        pending = i;
        toast(R.string.tts_preparing);
        if (ttsReady) {
            synthesize(i);
        } else if (tts == null) { // otherwise init is running and will pick up `pending`
            tts = new TextToSpeech(this, status -> handler.post(() -> onTtsInit(status))); // post: may fire inside the constructor
        }
    }

    private void onTtsInit(int status) {
        if (tts == null) return; // destroyed
        if (status != TextToSpeech.SUCCESS || tts.setLanguage(new Locale("ru")) < TextToSpeech.LANG_AVAILABLE) {
            ttsFailed();
            return;
        }
        ttsReady = true;
        tts.setOnUtteranceProgressListener(new UtteranceProgressListener() {
            @Override public void onStart(String id) {}
            @Override public void onDone(String id) { runOnUiThread(() -> onSynthesized(id)); }
            @Override public void onError(String id) {
                runOnUiThread(() -> { if (id.equals(String.valueOf(request))) ttsFailed(); });
            }
        });
        if (pending != -1) synthesize(pending);
    }

    private void synthesize(int i) {
        if (tts.synthesizeToFile(title(i) + ". " + texts[i], null, speech(i), String.valueOf(request))
                != TextToSpeech.SUCCESS) ttsFailed();
    }

    private void onSynthesized(String id) {
        if (pending == -1 || !id.equals(String.valueOf(request))) return;
        int i = pending;
        pending = -1;
        play(i, MediaPlayer.create(this, Uri.fromFile(speech(i))));
    }

    private File speech(int i) { return new File(getCacheDir(), "tts_" + number(i) + ".wav"); }

    /** Drops the engine too, so the next tap retries (the user may have just installed a voice). */
    private void ttsFailed() {
        shutdownTts();
        if (pending != -1) toast(R.string.tts_error);
        pending = -1;
    }

    private void shutdownTts() {
        if (tts != null) tts.shutdown();
        tts = null;
        ttsReady = false;
    }

    private void toast(int message) { Toast.makeText(this, message, Toast.LENGTH_SHORT).show(); }

    /** Syncs every control with the player state. */
    private void update() {
        boolean playing = player != null && player.isPlaying();
        findViewById(R.id.player).setVisibility(player == null ? View.GONE : View.VISIBLE);
        ImageButton play = findViewById(R.id.play);
        play.setImageResource(playing ? R.drawable.ic_pause : R.drawable.ic_play);
        play.setContentDescription(getString(playing ? R.string.pause : R.string.play));
        findViewById(R.id.root).setKeepScreenOn(playing);
        handler.removeCallbacks(ticker);
        ticker.run();
        adapter.notifyDataSetChanged();
    }

    private void showPosition(int ms) {
        seek.setProgress(ms);
        ((TextView) findViewById(R.id.elapsed)).setText(time(ms));
    }

    private static String time(int ms) {
        return String.format("%d:%02d", ms / 60000, ms / 1000 % 60);
    }

    private void release() {
        handler.removeCallbacks(ticker);
        if (player != null) player.release();
        player = null;
        current = -1;
        pending = -1;
        request++;
        if (ttsReady) tts.stop();
    }

    @Override
    public void onBackPressed() {
        if (findViewById(R.id.card).getVisibility() == View.VISIBLE) showList();
        else finish(); // default back only backgrounds a launcher activity on Android 12+
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        release();
        shutdownTts();
    }
}
