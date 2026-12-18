package com.example.neonkb;

import android.app.Service;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.PixelFormat;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class OverlayService extends Service {
    static final String SHOW = "com.example.neonkb.SHOW_FLOATERS";
    static final String HIDE = "com.example.neonkb.HIDE_FLOATERS";
    private WindowManager wm;
    private BubbleView clockView, musicView;
    private WindowManager.LayoutParams clockParams, musicParams;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private MediaController media;
    private String song = "Сейчас ничего не играет", artist = "";
    private boolean musicVisible, hiding;
    private final Runnable finishHide = this::removeAllNow;
    private final java.util.List<View> poppingViews = new java.util.ArrayList<>();
    private int screenW, screenH;

    private final Runnable ticker = new Runnable() {
        @Override public void run() {
            if (hiding || clockView == null) return;
            readMedia();
            clockView.invalidate();
            boolean shouldShowMusic = media != null;
            if (shouldShowMusic != musicVisible) {
                musicVisible = shouldShowMusic;
                if (musicVisible) addMusic(); else removeMusic();
            }
            if (musicView != null) musicView.invalidate();
            handler.postDelayed(this, 1000);
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        wm = (WindowManager)getSystemService(WINDOW_SERVICE);
        android.util.DisplayMetrics dm = new android.util.DisplayMetrics();
        wm.getDefaultDisplay().getRealMetrics(dm);
        screenW = dm.widthPixels;
        screenH = dm.heightPixels;
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? SHOW : intent.getAction();
        if (HIDE.equals(action)) hideWithPop(); else showBubbles();
        return START_NOT_STICKY;
    }

    private int dp(float v) { return (int)(v * getResources().getDisplayMetrics().density + .5f); }

    private WindowManager.LayoutParams makeParams(int w, int h, int x, int y) {
        int type = Build.VERSION.SDK_INT >= 26
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE;
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(w, h, type,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                        | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
                PixelFormat.TRANSLUCENT);
        if (Build.VERSION.SDK_INT >= 31) {
            p.flags |= WindowManager.LayoutParams.FLAG_BLUR_BEHIND;
            p.setBlurBehindRadius(dp(18));
        }
        p.gravity = Gravity.TOP | Gravity.LEFT;
        p.x = x; p.y = y;
        p.setTitle("Neon Keyboard widget");
        return p;
    }

    private void showBubbles() {
        handler.removeCallbacks(finishHide);
        hiding = false;
        if (Build.VERSION.SDK_INT >= 23 && !android.provider.Settings.canDrawOverlays(this)) return;
        if (clockView != null) return;
        clockView = new BubbleView(false);
        clockParams = makeParams(dp(60), dp(60), Math.max(dp(8), screenW / 5),
                Math.max(dp(50), screenH / 3));
        try {
            wm.addView(clockView, clockParams);
            readMedia();
            musicVisible = media != null;
            if (musicVisible) addMusic();
            handler.removeCallbacks(ticker);
            handler.post(ticker);
        } catch (RuntimeException e) {
            removeAllNow();
        }
    }

    private void addMusic() {
        if (musicView != null || clockView == null) return;
        musicView = new BubbleView(true);
        musicParams = makeParams(dp(196), dp(54), Math.max(dp(8), screenW - dp(210)),
                Math.max(dp(130), screenH / 2));
        try { wm.addView(musicView, musicParams); }
        catch (RuntimeException e) { musicView = null; musicParams = null; }
    }

    private void removeMusic() {
        if (musicView == null) return;
        try { wm.removeView(musicView); } catch (RuntimeException ignored) {}
        musicView = null;
        musicParams = null;
    }

    private void hideWithPop() {
        if (hiding) return;
        hiding = true;
        handler.removeCallbacks(ticker);
        if (clockView == null && musicView == null) { stopSelf(); return; }
        if (clockView != null) {
            BubbleView old = clockView; clockView = null;
            animateAndRemove(old);
        }
        if (musicView != null) {
            BubbleView old = musicView; musicView = null;
            animateAndRemove(old);
        }
        handler.postDelayed(finishHide, 360);
    }

    private void animateAndRemove(View view) {
        poppingViews.add(view);
        view.animate().scaleX(.05f).scaleY(.05f).alpha(0f).setDuration(320).withEndAction(() -> {
            try { wm.removeView(view); } catch (RuntimeException ignored) {}
            poppingViews.remove(view);
        }).start();
    }

    private void removeAllNow() {
        handler.removeCallbacks(ticker);
        if (clockView != null) { try { wm.removeView(clockView); } catch (RuntimeException ignored) {} clockView = null; }
        if (musicView != null) { try { wm.removeView(musicView); } catch (RuntimeException ignored) {} musicView = null; }
        for (View v : new java.util.ArrayList<>(poppingViews)) { try { wm.removeView(v); } catch (RuntimeException ignored) {} }
        poppingViews.clear();
        clockParams = null; musicParams = null;
        stopSelf();
    }

    private void readMedia() {
        try {
            MediaSessionManager manager = (MediaSessionManager)getSystemService(MEDIA_SESSION_SERVICE);
            List<MediaController> sessions = manager.getActiveSessions(new ComponentName(this, MediaListener.class));
            MediaController best = null;
            for (MediaController candidate : sessions) {
                PlaybackState state = candidate.getPlaybackState();
                if (candidate.getMetadata() != null && state != null
                        && (best == null || state.getState() == PlaybackState.STATE_PLAYING)) best = candidate;
            }
            media = best;
            if (best != null) {
                MediaMetadata md = best.getMetadata();
                song = md.getString(MediaMetadata.METADATA_KEY_TITLE);
                artist = md.getString(MediaMetadata.METADATA_KEY_ARTIST);
                if (song == null) song = "Без названия";
                if (artist == null) artist = "";
            }
        } catch (RuntimeException e) { media = null; }
    }

    @Override public void onDestroy() {
        handler.removeCallbacksAndMessages(null);
        removeAllViews();
        super.onDestroy();
    }

    private void removeAllViews() {
        if (wm == null) return;
        if (clockView != null) { try { wm.removeView(clockView); } catch (RuntimeException ignored) {} clockView = null; }
        if (musicView != null) { try { wm.removeView(musicView); } catch (RuntimeException ignored) {} musicView = null; }
        for (View v : new java.util.ArrayList<>(poppingViews)) { try { wm.removeView(v); } catch (RuntimeException ignored) {} }
        poppingViews.clear();
    }

    @Override public IBinder onBind(Intent intent) { return null; }

    private class BubbleView extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
        private final boolean musicBubble;
        private float downX, downY, startX, startY;
        private boolean moved;
        BubbleView(boolean music) { super(OverlayService.this); musicBubble = music; setLayerType(View.LAYER_TYPE_SOFTWARE, null); }
        @Override protected void onDraw(Canvas c) {
            super.onDraw(c);
            float w=getWidth(), h=getHeight(), r=h/2f;
            c.save(); c.rotate((float)Math.sin(android.os.SystemClock.uptimeMillis()/650f)*1.25f,w/2f,h/2f);
            RectF shell = new RectF(1,1,w-1,h-1);
            paint.setShadowLayer(dp(13),0,dp(4),0x883B82F6);
            paint.setShader(new android.graphics.LinearGradient(0,0,w,h,
                    new int[]{0xEE35435F,0xE51A2032,0xE91C2638},null,android.graphics.Shader.TileMode.CLAMP));
            c.drawRoundRect(shell,r,r,paint);
            paint.clearShadowLayer(); paint.setShader(null);
            paint.setShader(new android.graphics.RadialGradient(w*.22f,h*.08f,w*.72f,
                    new int[]{0x665EC8FF,0x223B82F6,0x003B82F6},null,android.graphics.Shader.TileMode.CLAMP));
            c.drawRoundRect(shell,r,r,paint);
            paint.setShader(null);
            paint.setShader(new android.graphics.LinearGradient(0,0,0,h,
                    new int[]{0x44FFFFFF,0x08FFFFFF,0x003B82F6},null,android.graphics.Shader.TileMode.CLAMP));
            c.drawRoundRect(new RectF(dp(5),dp(3),w-dp(5),h*.43f),r,r,paint);
            paint.setShader(null);
            if (!musicBubble) {
                String time=new SimpleDateFormat("HH:mm",Locale.getDefault()).format(new Date());
                paint.setColor(Color.WHITE); paint.setTextAlign(Paint.Align.CENTER); paint.setTextSize(dp(18));
                c.drawText(time,w/2,h/2+dp(7),paint);
                paint.setTextSize(dp(7)); paint.setColor(0xFFB9C1D0);
                c.drawText(new SimpleDateFormat("EEE, d MMM",Locale.getDefault()).format(new Date()),w/2,h/2+dp(22),paint);
            } else {
                paint.setTextAlign(Paint.Align.LEFT); paint.setColor(Color.WHITE); paint.setTextSize(dp(11));
                c.drawText(cut(song,w-dp(64)),dp(11),h/2-dp(2),paint);
                paint.setColor(0xFFB9C1D0); paint.setTextSize(dp(9));
                c.drawText(cut(artist,w-dp(64)),dp(11),h/2+dp(12),paint);
                float cx=w-dp(24),cy=h/2;
                paint.setColor(0xFFDA3045); c.drawCircle(cx,cy,dp(14),paint);
                paint.setColor(Color.WHITE);
                if(media!=null && media.getPlaybackState()!=null
                        && media.getPlaybackState().getState()==PlaybackState.STATE_PLAYING) {
                    c.drawRect(cx-dp(5),cy-dp(6),cx-dp(2),cy+dp(6),paint);
                    c.drawRect(cx+dp(2),cy-dp(6),cx+dp(5),cy+dp(6),paint);
                } else {
                    android.graphics.Path p=new android.graphics.Path();
                    p.moveTo(cx-dp(4),cy-dp(6)); p.lineTo(cx+dp(6),cy); p.lineTo(cx-dp(4),cy+dp(6)); p.close();
                    c.drawPath(p,paint);
                }
            }
            c.restore();
            postInvalidateDelayed(80);
        }
        private String cut(String s,float max) {
            if(s==null)return "";
            paint.setTextSize(dp(12));
            int n=paint.breakText(s,true,max,null);
            return n<s.length()?s.substring(0,Math.max(0,n-1))+"…":s;
        }
        @Override public boolean onTouchEvent(MotionEvent e) {
            WindowManager.LayoutParams lp=musicBubble?musicParams:clockParams;
            int action=e.getActionMasked();
            if(action==MotionEvent.ACTION_DOWN) {
                downX=e.getRawX(); downY=e.getRawY();
                startX=lp==null?0:lp.x; startY=lp==null?0:lp.y;
                moved=false; return true;
            }
            if(action==MotionEvent.ACTION_MOVE && lp!=null) {
                float dx=e.getRawX()-downX,dy=e.getRawY()-downY;
                if(Math.abs(dx)+Math.abs(dy)>dp(5))moved=true;
                lp.x=Math.max(0,Math.min(screenW-getWidth(),Math.round(startX+dx)));
                lp.y=Math.max(0,Math.min(screenH-getHeight(),Math.round(startY+dy)));
                try { wm.updateViewLayout(this,lp); } catch(RuntimeException ignored) {}
                return true;
            }
            if(action==MotionEvent.ACTION_UP) {
                if(musicBubble && !moved && media!=null) {
                    try {
                        if(media.getPlaybackState()!=null && media.getPlaybackState().getState()==PlaybackState.STATE_PLAYING)
                            media.getTransportControls().pause();
                        else media.getTransportControls().play();
                    } catch(RuntimeException ignored) {}
                }
                return true;
            }
            return true;
        }
    }
}
