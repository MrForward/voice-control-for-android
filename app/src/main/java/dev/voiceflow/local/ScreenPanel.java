package dev.voiceflow.local;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.speech.RecognizerIntent;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.util.*;

/** The panel is private to the service. A transcript never executes without Run. */
public final class ScreenPanel extends Activity {
    private AiPanel ai;
    private ScreenService service;
    private int id;
    private LinearLayout body;
    private EditText input;
    private TextView status;
    private boolean submitted;
    private static final int LIME=0xffc1f77a, LIGHT=0xfff4f8f4, MUTED=0xffbdd0c9;

    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private GradientDrawable bg(int color){
        GradientDrawable d=new GradientDrawable(); d.setCornerRadius(dp(15));d.setColor(color);return d;
    }
    private TextView text(String s,int size,int color){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        t.setPadding(0,dp(7),0,dp(7));body.addView(t,-1,-2);return t;
    }
    private LinearLayout row(){
        LinearLayout row=new LinearLayout(this);body.addView(row,-1,dp(56));return row;
    }
    private void button(LinearLayout row,String title,boolean accent,Runnable click){
        Button b=new Button(this);b.setText(title);b.setAllCaps(false);b.setTextSize(15);
        b.setBackground(bg(accent?LIME:0xff283b38));b.setTextColor(accent?0xff101918:LIGHT);
        b.setPadding(dp(4),0,dp(4),0);
        b.setOnClickListener(v->click.run());
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,dp(48),1);
        p.setMargins(0,dp(4),dp(5),dp(4));row.addView(b,p);
    }
    @Override public void onCreate(Bundle saved){
        super.onCreate(saved);
        id=getIntent().getIntExtra("session",-1);
        service=ScreenService.connected;
        if(service==null || !service.valid(id)){finish();return;}
        service.panel=this;
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        getWindow().setBackgroundDrawable(bg(0xff101918));
        getWindow().setSoftInputMode(WindowManager.LayoutParams.SOFT_INPUT_STATE_ALWAYS_HIDDEN |
                WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
        ScrollView scroll=new ScrollView(this);
        body=new LinearLayout(this);body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(18),dp(12),dp(14),dp(12));
        body.setFocusableInTouchMode(true);body.requestFocus();scroll.addView(body);
        text("▂▅▃   SCREEN CONTROLS",12,LIME);
        text(service.appName(),23,LIGHT).setTypeface(Typeface.DEFAULT_BOLD);
        status=text("Try “Scroll down” or “Find Settings”.",14,MUTED);
        input=new EditText(this);input.setSingleLine();input.setHint("Type a screen command");
        input.setHintTextColor(MUTED);input.setTextColor(LIGHT);input.setTextSize(16);
        input.setImeOptions(EditorInfo.IME_ACTION_GO|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        input.setOnEditorActionListener((v,a,e)->{
            if(a!=EditorInfo.IME_ACTION_GO)return false;
            submit();return true;
        });
        body.addView(input,-1,dp(52));
        ai=new AiPanel(this,input,null);
        LinearLayout voice=row();
        button(voice,"Speak",true,this::speak);button(voice,"Run",false,this::submit);button(voice,"Ask AI",false,ai::open);
        LinearLayout nav=row();
        button(nav,"Scroll up",false,()->done("up",""));
        button(nav,"Scroll down",false,()->done("down",""));
        button(nav,"Go back",false,()->done("back",""));
        LinearLayout leave=row();
        button(leave,"Dismiss",false,()->done("",""));
        button(leave,"End session",false,()->done("stop",""));
        List<String> labels=service.controls();
        text("LOCATE ON SCREEN",12,LIME);
        text(labels.isEmpty()?"No labeled buttons detected.":"Choose a label to outline it. You make the tap.",14,MUTED);
        for(String name:labels)button(row(),name,false,()->done("find",name));
        setContentView(scroll);
        getWindow().setLayout(Math.min(dp(460),getResources().getDisplayMetrics().widthPixels-dp(24)),-2);
    }
    private void submit(){
        ScreenCommand c=ScreenCommand.parse(input.getText().toString());
        switch(c.action){
            case "unknown":status.setText("Try “Go back”, “Scroll up” or “Find” plus a label.");break;
            case "list":status.setText("See the controls below. Tap a label to locate it.");break;
            default: done(c.action,c.value);
        }
    }
    private void speak(){
        try{
            startActivityForResult(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                .putExtra(RecognizerIntent.EXTRA_LANGUAGE,"en-US")
                .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true),42);
        }catch(RuntimeException missing){status.setText("Speech unavailable. Type a command instead.");}
    }
    @Override protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(code!=42 || data==null || result!=RESULT_OK)return;
        ArrayList<String> words=data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
        if(words!=null && !words.isEmpty()){input.setText(words.get(0));status.setText("Check the words, then tap Run.");}
    }
    private void done(String action,String label){
        if(submitted)return;
        submitted=true;finish();
        if(service!=null)service.close(id,action,label);
    }
    @Override public void onDestroy(){
        if(ai!=null)ai.close();
        if(!submitted && !isChangingConfigurations() && service!=null && service.panel==this)service.close(id,"","");
        super.onDestroy();
    }
}
