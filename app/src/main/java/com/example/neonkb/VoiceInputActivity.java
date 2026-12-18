package com.example.neonkb;

import android.app.Activity;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.*;
import android.os.Bundle;
import android.os.SystemClock;
import android.speech.RecognitionListener;
import android.speech.RecognizerIntent;
import android.speech.SpeechRecognizer;
import android.view.View;
import java.util.ArrayList;
import java.util.Locale;

public class VoiceInputActivity extends Activity {
    private static final int REQUEST_AUDIO = 41;
    private SpeechRecognizer recognizer;
    private VoiceFaceView face;
    private int theme;
    private boolean listening;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        theme=getSharedPreferences("kb",MODE_PRIVATE).getInt("theme",0);
        face=new VoiceFaceView(this,theme);
        setContentView(face);
        face.setOnClickListener(v -> finish());
        if (checkSelfPermission(android.Manifest.permission.RECORD_AUDIO)!=PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{android.Manifest.permission.RECORD_AUDIO},REQUEST_AUDIO);
        else startRecognition();
    }

    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] results) {
        super.onRequestPermissionsResult(requestCode,permissions,results);
        if(requestCode==REQUEST_AUDIO && results.length>0 && results[0]==PackageManager.PERMISSION_GRANTED) startRecognition();
        else { face.setState(VoiceFaceView.ERROR,"Нужен доступ к микрофону"); }
    }

    private void startRecognition() {
        if(!SpeechRecognizer.isRecognitionAvailable(this)){
            face.setState(VoiceFaceView.ERROR,"Распознавание речи недоступно"); return;
        }
        try {
            recognizer=SpeechRecognizer.createSpeechRecognizer(this);
            recognizer.setRecognitionListener(new RecognitionListener(){
                @Override public void onReadyForSpeech(Bundle params){ listening=true; face.setState(VoiceFaceView.LISTENING,"Слушаю тебя…"); }
                @Override public void onBeginningOfSpeech(){ face.setState(VoiceFaceView.HEARING,"Говори…"); }
                @Override public void onRmsChanged(float rmsdB){ face.setLevel(Math.max(0,Math.min(1,(rmsdB+2f)/14f))); }
                @Override public void onBufferReceived(byte[] buffer){}
                @Override public void onEndOfSpeech(){ face.setState(VoiceFaceView.PROCESSING,"Распознаю…"); }
                @Override public void onError(int error){ listening=false; face.setState(VoiceFaceView.ERROR,"Не расслышал. Нажми, чтобы закрыть"); }
                @Override public void onResults(Bundle results){
                    listening=false;
                    ArrayList<String> words=results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
                    if(words!=null&&!words.isEmpty()){ face.setState(VoiceFaceView.DONE,"Готово!"); KeyboardService.deliverVoiceText(words.get(0)); finish(); }
                    else face.setState(VoiceFaceView.ERROR,"Не удалось распознать речь");
                }
                @Override public void onPartialResults(Bundle partial){ face.setState(VoiceFaceView.HEARING,"Слышу: "+first(partial)); }
                @Override public void onEvent(int eventType,Bundle params){}
            });
            Intent intent=new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM);
            intent.putExtra(RecognizerIntent.EXTRA_LANGUAGE,Locale.getDefault().toLanguageTag());
            intent.putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS,true);
            intent.putExtra(RecognizerIntent.EXTRA_MAX_RESULTS,1);
            face.setState(VoiceFaceView.INTRO,"Подключаю микрофон…");
            face.postDelayed(()->{ if(!isFinishing()&&recognizer!=null) recognizer.startListening(intent); },650);
        } catch(RuntimeException e){ face.setState(VoiceFaceView.ERROR,"Не удалось запустить микрофон"); }
    }

    private String first(Bundle b){
        ArrayList<String> a=b.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION);
        return a==null||a.isEmpty()?"…":a.get(0);
    }

    @Override protected void onDestroy(){
        if(recognizer!=null){ try{recognizer.cancel();recognizer.destroy();}catch(RuntimeException ignored){} recognizer=null; }
        super.onDestroy();
    }

    static class VoiceFaceView extends View {
        static final int INTRO=0, LISTENING=1, HEARING=2, PROCESSING=3, DONE=4, ERROR=5;
        private final Paint p=new Paint(3);
        private final int theme;
        private int state=INTRO;
        private String caption="Подключаю микрофон…";
        private float level=.15f;
        private long started=SystemClock.uptimeMillis();
        VoiceFaceView(Activity a,int theme){super(a);this.theme=theme;setLayerType(View.LAYER_TYPE_SOFTWARE,null);}
        void setState(int s,String text){state=s;caption=text;started=SystemClock.uptimeMillis();invalidate();}
        void setLevel(float v){level=v;invalidate();}
        private float dp(float v){return v*getResources().getDisplayMetrics().density;}
        @Override protected void onDraw(Canvas c){
            super.onDraw(c);
            float w=getWidth(),h=getHeight(),cx=w/2,cy=h*.43f;
            float t=(SystemClock.uptimeMillis()-started)/1000f;
            int bg=theme==2?0xFFFFEAF0:theme==3?0xFF080808:theme==1?0xFF101B2A:0xFF171923;
            int accent=theme==2?0xFFFF82A5:theme==3?0xFFFFFFFF:theme==1?0xFF7EDCFF:0xFF8C9EFF;
            c.drawColor(bg);
            p.setShader(new RadialGradient(cx,cy,dp(190),accent&0x55FFFFFF,0,Shader.TileMode.CLAMP));
            c.drawCircle(cx,cy,dp(190),p);p.setShader(null);
            float pulse=1f+(float)Math.sin(t*3.2f)*(.025f+level*.035f);
            c.save();c.translate(cx,cy);c.scale(pulse,pulse);
            if(theme==2) drawCat(c,accent,t);
            else if(theme==3) drawNothing(c,t,accent);
            else drawOrbFace(c,accent,t);
            c.restore();
            p.setColor(theme==2?0xFF754454:theme==3?Color.WHITE:0xFFF4F6FF);
            p.setTextAlign(Paint.Align.CENTER);p.setTextSize(dp(21));p.setTypeface(Typeface.create("sans-serif-medium",Typeface.BOLD));
            c.drawText(theme==3?"NOTHING":theme==2?"MEOW MODE":"ГОЛОСОВОЙ ВВОД",cx,h*.72f,p);
            p.setTextSize(dp(15));p.setTypeface(Typeface.create("sans-serif",Typeface.NORMAL));
            c.drawText(caption,cx,h*.78f,p);
            if(state==LISTENING||state==HEARING){
                p.setColor(accent);p.setStrokeWidth(dp(3));p.setStyle(Paint.Style.STROKE);
                for(int i=0;i<5;i++){float a=(float)Math.sin(t*5+i)*dp(7+level*16);c.drawRoundRect(cx-dp(36)+i*dp(18),h*.85f-a,cx-dp(30)+i*dp(18),h*.85f+a,dp(5),dp(5),p);}
                p.setStyle(Paint.Style.FILL);
            } else if(state==PROCESSING){p.setColor(accent);p.setTextSize(dp(24));c.drawText("✦  ·  ✦",cx,h*.87f,p);}
            p.setColor(theme==3?0xFFAAAAAA:0xFF888888);p.setTextSize(dp(11));c.drawText("Нажми в любом месте, чтобы закрыть",cx,h*.94f,p);
            postInvalidateOnAnimation();
        }
        private void drawOrbFace(Canvas c,int accent,float t){
            p.setShader(new LinearGradient(-dp(90),-dp(90),dp(90),dp(90),new int[]{accent,0xFF38445C,0xFF202638},null,Shader.TileMode.CLAMP));
            c.drawCircle(0,0,dp(86),p);p.setShader(null);
            p.setColor(Color.WHITE);
            float blink=(Math.sin(t*1.6)>0.97)?dp(3):dp(12);
            c.drawOval(-dp(38),-dp(18),-dp(12),-dp(18)+blink*2,p);c.drawOval(dp(12),-dp(18),dp(38),-dp(18)+blink*2,p);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(4));
            RectF mouth=new RectF(-dp(18),dp(5),dp(18),dp(35));c.drawArc(mouth,15,150,false,p);p.setStyle(Paint.Style.FILL);
        }
        private void drawNothing(Canvas c,float t,int accent){
            p.setColor(0xFF151515);c.drawRoundRect(-dp(96),-dp(82),dp(96),dp(82),dp(28),dp(28),p);
            p.setColor(0xFF333333);c.drawRoundRect(-dp(91),-dp(77),dp(91),dp(77),dp(24),dp(24),p);
            p.setColor(Color.WHITE);
            float eyeH=state==PROCESSING?dp(5):state==ERROR?dp(9):dp(22);
            float eyeW=state==LISTENING||state==HEARING?dp(22):dp(15);
            c.drawRoundRect(-dp(53),-dp(24),-dp(53)+eyeW,-dp(24)+eyeH,dp(8),dp(8),p);
            c.drawRoundRect(dp(30),-dp(24),dp(30)+eyeW,-dp(24)+eyeH,dp(8),dp(8),p);
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(4));
            RectF mouth=new RectF(-dp(22),dp(4),dp(22),dp(state==ERROR?18:35));
            c.drawArc(mouth,state==ERROR?190:15,state==ERROR?160:150,false,p);p.setStyle(Paint.Style.FILL);
        }
        private void drawCat(Canvas c,int accent,float t){
            Path ears=new Path();ears.moveTo(-dp(70),-dp(30));ears.lineTo(-dp(80),-dp(112));ears.lineTo(-dp(18),-dp(72));ears.close();
            ears.moveTo(dp(70),-dp(30));ears.lineTo(dp(80),-dp(112));ears.lineTo(dp(18),-dp(72));ears.close();
            p.setColor(0xFFFFB6C8);c.drawPath(ears,p);
            p.setColor(0xFFFFD8E2);c.drawRoundRect(-dp(76),-dp(66),dp(76),dp(76),dp(58),dp(58),p);
            p.setColor(0xFF573747);
            float eye=state==HEARING?dp(8):dp(13);
            c.drawOval(-dp(42),-dp(14),-dp(42)+dp(18),-dp(14)+eye,p);c.drawOval(dp(24),-dp(14),dp(42),-dp(14)+eye,p);
            p.setColor(0xFFFF86A8);Path nose=new Path();nose.moveTo(-dp(7),dp(14));nose.lineTo(dp(7),dp(14));nose.lineTo(0,dp(22));nose.close();c.drawPath(nose,p);
            p.setColor(0xFF754454);p.setStrokeWidth(dp(2));
            for(int i=0;i<3;i++){float yy=dp(16+i*9);c.drawLine(-dp(20),yy,-dp(67),yy-dp(5),p);c.drawLine(dp(20),yy,dp(67),yy-dp(5),p);}
            p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(dp(3));c.drawArc(new RectF(-dp(14),dp(18),dp(14),dp(42)),15,150,false,p);p.setStyle(Paint.Style.FILL);
        }
    }
}
