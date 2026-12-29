package dev.voiceflow.local;

import android.app.Activity;
import android.app.AlertDialog;
import android.os.*;
import android.text.InputType;
import android.view.*;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.io.IOException;
import java.net.URI;
import java.util.concurrent.*;

/** Opt-in provider. Only an explicitly confirmed text request may leave this panel. */
final class AiPanel {
    private static final Handler UI = new Handler(Looper.getMainLooper());
    private static final ExecutorService IO = Executors.newSingleThreadExecutor();
    private static final Runnable EXPIRE = AiPanel::forget;
    private static AiClient client;
    private static long expires;
    private final Activity owner;
    private final EditText command, caption;
    private Future<?> pending;
    private int ticket;
    private AlertDialog dialog;

    AiPanel(Activity owner,EditText command,EditText caption){
        this.owner=owner;this.command=command;this.caption=caption;
    }
    private static void forget(){
        UI.removeCallbacks(EXPIRE);
        AiClient old=client;
        client=null;
        if(old!=null)new Thread(old::cancel,"disconnect-ai").start();
    }
    private static boolean active(){
        if(client!=null && SystemClock.elapsedRealtime()>=expires)forget();
        return client!=null;
    }
    private int dp(int n){return Math.round(n*owner.getResources().getDisplayMetrics().density);}
    private LinearLayout form(){
        LinearLayout box=new LinearLayout(owner);box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22),dp(10),dp(22),dp(8));return box;
    }
    private void info(LinearLayout box,String text){
        TextView t=new TextView(owner);t.setTextSize(15);t.setText(text);
        t.setPadding(0,dp(6),0,dp(6));box.addView(t);
    }
    private EditText field(LinearLayout box,String hint,boolean secret){
        EditText e=new EditText(owner);e.setHint(hint);e.setSingleLine();
        e.setInputType(InputType.TYPE_CLASS_TEXT | (secret?InputType.TYPE_TEXT_VARIATION_PASSWORD:
                InputType.TYPE_TEXT_FLAG_NO_SUGGESTIONS));
        e.setImeOptions(EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        e.setSaveEnabled(false);e.setImportantForAutofill(View.IMPORTANT_FOR_AUTOFILL_NO);
        e.setFilterTouchesWhenObscured(true);e.setTextSize(16);box.addView(e,-1,dp(52));return e;
    }
    private AlertDialog show(AlertDialog.Builder b){
        dialog=b.create();
        dialog.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        dialog.show();
        dialog.getButton(AlertDialog.BUTTON_POSITIVE).setFilterTouchesWhenObscured(true);
        return dialog;
    }
    private ScrollView wrap(LinearLayout box){
        ScrollView scroll=new ScrollView(owner);scroll.addView(box);return scroll;
    }
    void open(){
        if(!active()){setup();return;}
        AiClient provider=client;
        LinearLayout box=form();
        info(box,provider.model+"\n"+provider.base);
        info(box,"Only the text below and command instructions go to this provider. No photos, screen labels or history. Usage may cost money.");
        EditText request=field(box,"Ask your model",false);
        request.setText(command.getText().toString());
        request.setSingleLine(false);request.setMaxLines(4);
        request.getLayoutParams().height=dp(94);
        info(box,"Disconnect removes the session key. Sessions last 15 minutes.");
        AlertDialog d=show(new AlertDialog.Builder(owner).setTitle("Ask AI")
            .setView(wrap(box)).setNegativeButton("Cancel",null)
            .setNeutralButton("Disconnect",(a,w)->{forget();toast("AI disconnected.");})
            .setPositiveButton("Send",null));
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            String prompt=request.getText().toString().trim();
            if(prompt.isEmpty() || prompt.length()>2000){request.setError("Enter 1–2,000 characters.");return;}
            d.dismiss();send(provider,prompt);
        });
    }
    private void setup(){
        LinearLayout box=form();
        info(box,"Choose a Chat Completions provider. Use a limited key or a gateway you trust. The key goes to the selected host with each request.");
        LinearLayout row=new LinearLayout(owner);box.addView(row);
        EditText base=field(box,"HTTPS base URL",false);
        EditText model=field(box,"Model ID",false);
        EditText key=field(box,"API key (optional for local servers)",true);
        String[] names={"OpenAI","Gemini","Custom"};
        String[] urls={"https://api.openai.com/v1","https://generativelanguage.googleapis.com/v1beta/openai",""};
        for(int i=0;i<names.length;i++){
            final String url=urls[i];
            Button b=new Button(owner);b.setText(names[i]);b.setAllCaps(false);b.setTextSize(13);
            b.setPadding(0,0,0,0);
            b.setOnClickListener(v->{key.setText("");model.setText("");base.setText(url);});
            row.addView(b,new LinearLayout.LayoutParams(0,dp(48),1));
        }
        info(box,"Use the API base, without /chat/completions. Settings stay in memory for 15 minutes. Never enter a password.");
        AlertDialog d=show(new AlertDialog.Builder(owner).setTitle("Bring your own AI")
            .setView(wrap(box)).setNegativeButton("Cancel",null).setPositiveButton("Continue",null));
        d.setOnDismissListener(a->key.setText(""));
        d.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v->{
            try{
                AiClient configured=new AiClient(base.getText().toString().trim(),model.getText().toString().trim(),
                        key.getText().toString().trim());
                if(configured.base.endsWith("/chat/completions")){base.setError("Remove /chat/completions.");return;}
                forget();client=configured;expires=SystemClock.elapsedRealtime()+900000;
                UI.postDelayed(EXPIRE,900000);
                d.dismiss();open();
            }catch(IllegalArgumentException bad){toast(bad.getMessage());}
        });
    }
    private void toast(String text){Toast.makeText(owner,text,Toast.LENGTH_LONG).show();}
    private void cancel(){
        ticket++;
        if(pending!=null){
            pending.cancel(true);pending=null;
            AiClient old=client;
            if(old!=null)new Thread(old::cancel,"cancel-ai").start();
        }
    }
    void close(){
        cancel();
        if(dialog!=null && dialog.isShowing())dialog.dismiss();
    }
    private void send(AiClient provider,String prompt){
        if(!active() || client!=provider){toast("Session expired. Connect again.");return;}
        int id=++ticket;
        AlertDialog progress=show(new AlertDialog.Builder(owner).setTitle("Asking your model")
            .setMessage(URI.create(provider.base).getHost())
            .setNegativeButton("Cancel",(d,w)->cancel()).setOnCancelListener(d->cancel()));
        String system=caption==null?AiSuggestion.SCREEN:AiSuggestion.HOME;
        pending=IO.submit(()->{
            String message=null, error=null;
            try{message=provider.request(system,prompt);}
            catch(IOException e){error=e.getMessage();}
            catch(RuntimeException e){error="Provider unavailable.";}
            final String failure=error;
            AiSuggestion result=AiSuggestion.parse(message,caption==null);
            UI.post(()->{
                if(ticket!=id || owner.isFinishing() || owner.isDestroyed())return;
                pending=null;progress.dismiss();
                if(!active() || client!=provider){toast("Session expired.");return;}
                if(result==null){
                    show(new AlertDialog.Builder(owner).setTitle("No action taken")
                        .setMessage(failure==null?"The model returned an unsupported suggestion. Try rephrasing.":failure)
                        .setPositiveButton("Close",null));return;
                }
                boolean action=result.kind.equals("command"), draft=result.kind.equals("caption");
                AlertDialog.Builder b=new AlertDialog.Builder(owner)
                    .setTitle(action?"Suggested command":draft?"Suggested caption":"AI response")
                    .setMessage(result.text+(action?"\n\nCheck the command before you tap Run.":""))
                    .setNegativeButton("Close",null);
                if(action || draft)b.setPositiveButton(action?"Load command":"Use caption",(d,w)->{
                    (action?command:caption).setText(result.text);
                });
                show(b);
            });
        });
    }
}
