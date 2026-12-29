package dev.voiceflow.local;

import android.app.*;
import android.content.*;
import android.content.pm.ResolveInfo;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.*;
import android.speech.RecognizerIntent;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import androidx.core.content.FileProvider;
import java.io.*;
import java.util.*;
import java.util.concurrent.*;

public final class MainActivity extends Activity {
    private static final int BG=0xff101918, TILE=0xff20302e, GREEN=0xffc1f77a,
            INK=0xfff4f8f4, MUTED=0xffadc3bc, VOICE=1, PICK=2, CAMERA=3;
    private final ExecutorService worker=Executors.newSingleThreadExecutor();
    private int generation;
    private Bitmap original, current;
    private String effect="none", nextEffect="none", nextCaption="";
    private boolean nextReview;
    private File capture;
    private AiPanel ai;
    private LinearLayout body, saved;
    private TextView status;
    private EditText query, caption;
    private ImageView preview;
    private SharedPreferences routines;

    private int dp(int n){ return Math.round(n*getResources().getDisplayMetrics().density); }
    private GradientDrawable surface(int color,int r){
        GradientDrawable d=new GradientDrawable();
        d.setCornerRadius(dp(r)); d.setColor(color); return d;
    }
    private <T extends View> T add(LinearLayout parent,T view,int height,int gap){
        boolean row=parent.getOrientation()==LinearLayout.HORIZONTAL;
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(row?0:-1,height,row?1:0);
        if(row) p.setMarginEnd(dp(5)); else p.topMargin=dp(gap);
        parent.addView(view,p); return view;
    }
    private LinearLayout line(){
        return add(body,new LinearLayout(this),dp(52),8);
    }
    private TextView text(String value,int size,int color,int gap){
        TextView t=new TextView(this);
        t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if(color==GREEN || size>24) t.setTypeface(Typeface.DEFAULT_BOLD);
        return add(body,t,-2,gap);
    }
    private void button(LinearLayout parent,String title,boolean accent,Runnable task){
        Button b=new Button(this);
        b.setText(title); b.setTextSize(14); b.setAllCaps(false); b.setPadding(4,0,4,0);
        b.setBackground(surface(accent?GREEN:TILE,16)); b.setTextColor(accent?BG:INK);
        b.setOnClickListener(v->task.run()); add(parent,b,dp(48),8);
    }
    private EditText field(String hint){
        EditText e=new EditText(this); e.setTextSize(16); e.setTextColor(INK);
        e.setHint(hint); e.setHintTextColor(MUTED); e.setBackground(surface(TILE,16));
        e.setPadding(dp(16),dp(16),dp(16),dp(16)); return add(body,e,-2,10);
    }

    @Override public void onCreate(Bundle state){
        super.onCreate(state);
        routines=getSharedPreferences("routines",MODE_PRIVATE);
        ScrollView scroll=new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(i.getSystemWindowInsetLeft(),i.getSystemWindowInsetTop(),
                    i.getSystemWindowInsetRight(),i.getSystemWindowInsetBottom()); return i;
        });
        body=new LinearLayout(this); body.setOrientation(LinearLayout.VERTICAL);
        body.setPadding(dp(20),dp(12),dp(16),dp(40)); scroll.addView(body);
        body.setFocusableInTouchMode(true); body.requestFocus();
        text("▂▅▃▇▅   VOICE CONTROL",13,GREEN,12);
        text("What’s next?",34,INK,16);
        status=text("Try “Draft a post about DevFest and review”.",15,MUTED,5);
        query=field("Type a command");
        query.setSingleLine(); query.setImeOptions(EditorInfo.IME_ACTION_GO);
        query.setOnEditorActionListener((v,id,event)->{
            if(id!=EditorInfo.IME_ACTION_GO && id!=EditorInfo.IME_NULL) return false;
            if(event==null || event.getAction()==KeyEvent.ACTION_DOWN) submit();
            return true;
        });
        LinearLayout actions=line();
        button(actions,"Speak",true,this::listen);
        button(actions,"Run",false,this::submit);
        button(actions,"Stop",false,this::stop);
        LinearLayout modes=line();
        button(modes,"Screen controls",false,this::screenSetup);
        button(modes,"Ask AI",false,()->ai.open());
        text("PHOTO ROUTINE",12,GREEN,20);
        LinearLayout sources=line();
        button(sources,"Take selfie",false,()->source(true));
        button(sources,"Choose photo",false,()->source(false));
        preview=add(body,new ImageView(this),dp(228),8);
        preview.setContentDescription("Edited photo"); preview.setVisibility(View.GONE);
        LinearLayout edits=line();
        button(edits,"Glasses",false,()->edit("glasses"));
        button(edits,"Moustache",false,()->edit("moustache"));
        LinearLayout colors=line();
        button(colors,"Black & white",false,()->edit("mono"));
        button(colors,"Original",false,()->edit("none"));
        caption=field("Write a caption or use {event} in a routine");
        caption.setMinLines(2);
        ai=new AiPanel(this,query,caption);
        LinearLayout finish=line();
        button(finish,"Save routine",false,()->save(""));
        button(finish,"Review draft",true,this::review);
        button(body,"Clear photo and caption",false,()->{
            stop(); original=current=null; effect="none"; caption.setText("");
            preview.setImageDrawable(null); preview.setVisibility(View.GONE); status.setText("Draft cleared.");
        });
        text("SAVED ROUTINES",12,GREEN,24);
        saved=add(body,new LinearLayout(this),-2,4); saved.setOrientation(LinearLayout.VERTICAL);
        listRoutines();
        text("Speak uses your phone’s speech provider, which may process audio online. Typed commands and photo effects run locally.",14,MUTED,22);
        setContentView(scroll);
        if(state!=null){
            if(state.getString("capture")!=null) capture=new File(state.getString("capture"));
            nextCaption=state.getString("nextCaption","");
            nextEffect=state.getString("nextEffect","none");
            nextReview=state.getBoolean("nextReview");
        }
        File[] old=photos().listFiles();
        if(old!=null) for(File f:old) if(f.lastModified()<System.currentTimeMillis()-86400000L) f.delete();
    }

    private void screenSetup(){
        ScreenService service=ScreenService.connected;
        boolean running=service!=null && service.running();
        AlertDialog.Builder prompt=new AlertDialog.Builder(this)
            .setTitle(running?"Screen controls are on":"Control another app")
            .setMessage("Optional Android Accessibility access lets Voice Control read window contents and navigate other apps. Tap the floating button to inspect visible control labels. Scroll, go back or find a label one step at a time.\n\nLabels stay in memory on this phone. No screenshots or automatic taps. Speech uses Android’s provider and may go online.\n\nSessions end after 10 minutes or when you tap End session. Turn the service off in Accessibility settings to revoke access.")
            .setNegativeButton("Cancel",null);
        if(service==null){
            prompt.setPositiveButton("Accessibility settings",(d,w)->
                launch(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),0));
            status.setText("Enable Voice Control screen controls, then return here to start.");
        }else{
            prompt.setNeutralButton("Settings",(d,w)->launch(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS),0));
            prompt.setPositiveButton(running?"End session":"Start session",(d,w)->{
                if(running){ service.end(); status.setText("Screen controls stopped."); }
                else status.setText(service.begin()?"Open another app and tap the floating button.":"Unable to start. Check Accessibility settings.");
            });
        }
        prompt.show();
    }
    private void stop(){
        if(ScreenService.connected!=null)ScreenService.connected.end();
        generation++; nextEffect="none"; nextCaption=""; nextReview=false;
        status.setText("Stopped pending edits. Your current draft is unchanged.");
    }
    @Override protected void onDestroy(){ ai.close(); generation++; worker.shutdownNow(); super.onDestroy(); }
    @Override protected void onSaveInstanceState(Bundle out){
        if(capture!=null) out.putString("capture",capture.getPath());
        out.putString("nextCaption",nextCaption);
        out.putString("nextEffect",nextEffect);
        out.putBoolean("nextReview",nextReview);
        super.onSaveInstanceState(out);
    }
    private void submit(){
        String raw=query.getText().toString();
        query.clearFocus();
        ((android.view.inputmethod.InputMethodManager)getSystemService(INPUT_METHOD_SERVICE))
                .hideSoftInputFromWindow(query.getWindowToken(),0);
        PhotoPlan plan=PhotoPlan.parse(raw);
        if(plan!=null){execute(plan);return;}
        Command c=Command.parse(raw);
        switch(c.action){
            case "selfie": source(true); break;
            case "pick": source(false); break;
            case "effect": edit(c.value); break;
            case "draft":
                generation++;
                caption.setText(draftFor(c.value));
                status.setText("Caption ready. Edit it below."); break;
            case "review": case "share": review(); break;
            case "save": save(c.value); break;
            case "run": replay(c.value); break;
            case "stop": stop(); break;
            case "timer":
                launch(new Intent(AlarmClock.ACTION_SET_TIMER)
                        .putExtra(AlarmClock.EXTRA_LENGTH,Integer.parseInt(c.value)),0); break;
            case "search":
                launch(new Intent(Intent.ACTION_WEB_SEARCH).putExtra(SearchManager.QUERY,c.value),0); break;
            case "open": openApp(c.value); break;
            default: status.setText("Try “Open Maps” or tap Ask AI to interpret your request.");
        }
    }
    private String draftFor(String event){
        return "A moment from "+(event.isEmpty()?"today":event)+". What would you build with this crew?";
    }
    private void execute(PhotoPlan plan){
        generation++;
        boolean fresh=!plan.source.equals("current");
        String words=plan.event==null ? (fresh?"":caption.getText().toString()) : draftFor(plan.event);
        if(fresh){
            nextCaption=words;
            nextEffect=plan.effect.equals("keep")?"none":plan.effect;
            nextReview=plan.review;
            choose(plan.source.equals("selfie"));
            return;
        }
        if(!plan.effect.equals("keep")){
            edit(plan.effect,words,plan.review);
        }else{
            caption.setText(words);
            status.setText("Caption ready. Edit it below.");
            if(plan.review)review();
        }
    }
    private void openApp(String name){
        Intent launcher=new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER);
        ResolveInfo match=null;
        for(ResolveInfo r:getPackageManager().queryIntentActivities(launcher,0)){
            if(!name.equalsIgnoreCase(r.loadLabel(getPackageManager()).toString())) continue;
            if(match!=null){status.setText("Multiple matching apps. Open one from your launcher.");return;}
            match=r;
        }
        if(match==null){status.setText("Use the exact installed app name, e.g. “Open Settings”.");return;}
        launch(launcher.setClassName(match.activityInfo.packageName,match.activityInfo.name),0);
    }
    private void launch(Intent i,int code){
        try{
            if(code==0) startActivity(i); else startActivityForResult(i,code);
            status.setText("Opened Android’s handler. Check the result there.");
        } catch(RuntimeException e){ status.setText("No available app for this action. Try another command."); }
    }
    private void listen(){
        new AlertDialog.Builder(this).setTitle("Use Android speech recognition?")
            .setMessage("Your speech provider may send audio online. Check the transcript, then tap Run.")
            .setNegativeButton("Cancel",null).setPositiveButton("Speak",(d,w)->
                launch(new Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL,RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE,"en-US")
                    .putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE,true),VOICE)).show();
    }
    private File photos(){ File dir=new File(getCacheDir(),"photos"); dir.mkdirs(); return dir; }
    private Uri uri(File f){return FileProvider.getUriForFile(this,getPackageName()+".files",f);}
    private void source(boolean camera){ nextEffect="none"; nextCaption=""; nextReview=false; choose(camera); }
    private void choose(boolean camera){
        generation++;
        if(!camera){
            launch(new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                    .setType("image/*"),PICK); return;
        }
        try{
            capture=File.createTempFile("snap",".jpg",photos());
            launch(new Intent(MediaStore.ACTION_IMAGE_CAPTURE)
                    .putExtra(MediaStore.EXTRA_OUTPUT,uri(capture))
                    .putExtra("android.intent.extra.USE_FRONT_CAMERA",true)
                    .addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION|Intent.FLAG_GRANT_READ_URI_PERMISSION),CAMERA);
        }catch(IOException e){status.setText("Cannot create a camera file.");}
    }
    @Override protected void onActivityResult(int code,int result,Intent data){
        super.onActivityResult(code,result,data);
        if(result!=RESULT_OK){status.setText("Cancelled.");return;}
        if(code==VOICE){
            ArrayList<String> words=data==null?null:data.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS);
            if(words!=null && !words.isEmpty()){ query.setText(words.get(0)); status.setText("Check the words, then tap Run."); }
            return;
        }
        Uri u=code==CAMERA && capture!=null ? uri(capture) : data==null?null:data.getData();
        if(u==null){status.setText("Choose a photo again.");return;}
        int ticket=++generation;
        String preset=nextEffect, draft=nextCaption;
        boolean showReview=nextReview;
        nextReview=false; nextCaption=""; nextEffect="none";
        status.setText("Loading photo…");
        worker.execute(()->{
            try{
                Bitmap b=ImageDecoder.decodeBitmap(ImageDecoder.createSource(getContentResolver(),u),(decoder,info,src)->{
                    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                    int w=info.getSize().getWidth(), h=info.getSize().getHeight();
                    double scale=Math.min(1,1600.0/Math.max(w,h));
                    decoder.setTargetSize(Math.max(1,(int)(w*scale)),Math.max(1,(int)(h*scale)));
                });
                runOnUiThread(()->{
                    if(ticket!=generation)return;
                    original=current=b; effect="none"; caption.setText(draft);
                    preview.setImageBitmap(b); preview.setVisibility(View.VISIBLE);
                    status.setText("Photo ready. Try “Add glasses”.");
                    if(!preset.equals("none"))edit(preset,null,showReview);
                    else if(showReview)review();
                });
            }catch(Exception e){runOnUiThread(()->{if(ticket==generation)status.setText("Cannot read that image. Choose another.");});}
        });
    }
    private void edit(String requested){edit(requested,null,false);}
    private void edit(String requested,String words,boolean showReview){
        if(original==null){status.setText("Take or choose a photo first.");return;}
        Bitmap input=original;
        int ticket=++generation;
        status.setText("Updating preview…");
        worker.execute(()->{
            try{
                Bitmap result=PhotoEffects.apply(input,requested);
                runOnUiThread(()->{
                    if(ticket!=generation)return;
                    effect=requested; current=result; preview.setImageBitmap(result);
                    if(words!=null)caption.setText(words);
                    status.setText(requested.equals("none")?"Original restored.":requested.equals("mono")?
                            "Black & white applied.":"Check the effect on each face.");
                    if(showReview)review();
                });
            }catch(Exception e){runOnUiThread(()->{if(ticket==generation)status.setText("No usable face. Try a bright, front-facing photo.");});}
        });
    }

    private void save(String suggested){
        EditText name=new EditText(this); name.setHint("Hackathon Mode"); name.setText(suggested);
        new AlertDialog.Builder(this).setTitle("Save photo routine")
            .setMessage("Store the current effect ("+effect+") and caption locally. Use {event} in the caption to prompt for a new event each time. No photo is saved in the routine.")
            .setView(name).setNegativeButton("Cancel",null).setPositiveButton("Save",(d,w)->{
                String n=name.getText().toString().trim();
                if(n.isEmpty() || n.length()>64){ status.setText("Enter a name with 1–64 characters."); return; }
                if(findName(n)!=null){status.setText("Name already used. Choose a new name.");return;}
                routines.edit().putString(n,effect+"\n"+caption.getText()).apply();
                listRoutines(); status.setText("Saved "+n+". Say “Run "+n+"” to reuse it.");
            }).show();
    }
    private String findName(String name){
        for(String n:routines.getAll().keySet())if(n.equalsIgnoreCase(name))return n;
        return null;
    }
    private void listRoutines(){
        saved.removeAllViews();
        if(routines.getAll().isEmpty()){
            TextView help=new TextView(this); help.setTextColor(MUTED);
            help.setText("Save an effect and caption to reuse with a new photo.");
            add(saved,help,-2,8);return;
        }
        for(String name:new TreeSet<>(routines.getAll().keySet()))
            button(saved,name,false,()->replay(name));
    }
    private void replay(String requested){
        String n=findName(requested);
        if(n==null){status.setText("No saved routine with that name.");return;}
        String[] parts=routines.getString(n,"none\n").split("\n",2);
        EditText event=new EditText(this); event.setHint("Event name");
        LinearLayout options=new LinearLayout(this);
        options.setOrientation(LinearLayout.VERTICAL);
        options.setPadding(dp(22),dp(8),dp(22),dp(12));
        TextView summary=new TextView(this);
        summary.setText("Effect • "+parts[0]+"\n"+parts[1]);
        summary.setMaxLines(4);
        add(options,summary,-2,0);
        boolean ask=parts[1].contains("{event}");
        if(ask)add(options,event,-2,6);
        AlertDialog dialog=new AlertDialog.Builder(this).setTitle(n)
            .setView(options).setNegativeButton("Cancel",null)
            .setNeutralButton("Delete",(d,w)->new AlertDialog.Builder(this).setTitle("Delete "+n+"?")
                .setNegativeButton("Cancel",null).setPositiveButton("Delete",(a,b)->{
                    routines.edit().remove(n).apply(); listRoutines(); status.setText("Routine deleted.");
                }).show()).create();
        String[] titles={"Take selfie","Choose photo","Use caption only"};
        for(int i=0;i<titles.length;i++){
            final int action=i;
            if(action==2 && parts[1].trim().isEmpty())continue;
            button(options,titles[i],action==0,()->{
                String value=event.getText().toString().trim();
                if(ask && value.isEmpty()){event.setError("Enter an event name.");return;}
                dialog.dismiss();
                String words=parts[1].replace("{event}",value);
                if(action==2){
                    stop();
                    original=current=null; effect="none";
                    preview.setImageDrawable(null); preview.setVisibility(View.GONE);
                    caption.setText(words); status.setText("Caption restored. No photo attached.");
                }else{
                    nextEffect=parts[0]; nextCaption=words; nextReview=false;
                    choose(action==0);
                }
            });
        }
        dialog.show();
    }
    private void review(){
        generation++;
        String words=caption.getText().toString().trim();
        Bitmap image=current;
        if(image==null && words.isEmpty()){status.setText("Add a photo or caption before sharing.");return;}
        AlertDialog.Builder dialog=new AlertDialog.Builder(this).setTitle("Review draft")
            .setMessage(words+"\n\nChoose a destination and finish there. Some apps ignore captions.")
            .setNegativeButton("Cancel",null)
            .setPositiveButton("Choose app",(d,w)->share(image,words));
        if(image!=null){
            ImageView v=new ImageView(this); v.setImageBitmap(image); v.setAdjustViewBounds(true);
            v.setMaxHeight(dp(240)); dialog.setView(v);
        }
        if(!words.isEmpty())dialog.setNeutralButton("Copy text",(d,w)->
            getSystemService(ClipboardManager.class).setPrimaryClip(ClipData.newPlainText("Caption",words)));
        dialog.show();
    }
    private void share(Bitmap image,String words){
        int ticket=++generation;
        worker.execute(()->{
            try{
                Intent out=new Intent(Intent.ACTION_SEND).setType(image==null?"text/plain":"image/jpeg");
                if(!words.isEmpty())out.putExtra(Intent.EXTRA_TEXT,words);
                if(image!=null){
                    File f=File.createTempFile("edit",".jpg",photos());
                    try(OutputStream stream=new FileOutputStream(f)){
                        if(!image.compress(Bitmap.CompressFormat.JPEG,92,stream))throw new IOException();
                    }
                    Uri u=uri(f); out.putExtra(Intent.EXTRA_STREAM,u);
                    out.setClipData(ClipData.newRawUri("Photo",u)); out.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                }
                runOnUiThread(()->{if(ticket==generation)launch(Intent.createChooser(out,"Share draft"),0);});
            }catch(Exception e){runOnUiThread(()->{if(ticket==generation)status.setText("Unable to prepare draft.");});}
        });
    }
}
