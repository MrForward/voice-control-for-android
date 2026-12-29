package dev.fixture.camera;

import android.app.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.view.*;
import android.view.accessibility.*;
import java.util.*;

/** Only runs in a disposable emulator. Leave the service running while inspecting the app. */
public final class Navigation extends Instrumentation {
    private UiAutomation ui;
    private boolean ai;
    private void type(int index,String text){
        ArrayDeque<AccessibilityNodeInfo> q=new ArrayDeque<>();
        q.add(ui.getRootInActiveWindow());
        while(!q.isEmpty()){
            AccessibilityNodeInfo n=q.remove();
            if(n.isEditable() && index--==0){
                Bundle arg=new Bundle();
                arg.putCharSequence(AccessibilityNodeInfo.ACTION_ARGUMENT_SET_TEXT_CHARSEQUENCE,text);
                if(!n.performAction(AccessibilityNodeInfo.ACTION_SET_TEXT,arg))throw new AssertionError("Cannot fill field");
                SystemClock.sleep(250);return;
            }
            for(int i=0;i<n.getChildCount();i++){
                AccessibilityNodeInfo c=n.getChild(i);if(c!=null)q.add(c);
            }
        }
        throw new AssertionError("Missing edit field");
    }
    private void ask(String question){
        tap("Ask AI");
        find("Send");type(0,question);tap("Send");
    }
    private void aiTest(){
        tap("Ask AI");
        find("Bring your own AI");
        type(0,"https://localhost:8443/v1");type(1,"demo");type(2,"fakekey");
        tap("Continue");find("Send");type(0,"tea break");tap("Send");
        find("Suggested command");tap("Load command");find("timer 5 minutes");
        ask("team day");tap("Use caption");find("What a team");
        ask("bad task");find("No action taken");tap("Close");find("timer 5 minutes");
        ask("hello");find("Ready");tap("Close");
        tap("Ask AI");tap("Disconnect");tap("Ask AI");find("Bring your own AI");tap("Cancel");
    }
    private static final String APP="io.github.mrforward.voicecontrol";
    private static final String FIX="dev.fixture.camera";
    @Override public void onCreate(Bundle args){super.onCreate(args);ai=args!=null && "true".equals(args.getString("ai"));start();}
    private void log(String value){
        Bundle result=new Bundle();result.putString("stream",value+"\n");sendStatus(1,result);
    }
    private void launch(String pkg,String cls){
        try (java.io.InputStream stream=new ParcelFileDescriptor.AutoCloseInputStream(
                ui.executeShellCommand("am start -W -n "+pkg+"/"+cls))){
            while(stream.read()!=-1){}
        }catch(java.io.IOException e){throw new AssertionError(e);}
        SystemClock.sleep(1200);
    }
    private void touch(int x,int y){
        long now=SystemClock.uptimeMillis();
        for(int action:new int[]{MotionEvent.ACTION_DOWN,MotionEvent.ACTION_UP}){
            MotionEvent e=MotionEvent.obtain(now,SystemClock.uptimeMillis(),action,x,y,0);
            e.setSource(InputDevice.SOURCE_TOUCHSCREEN);
            ui.injectInputEvent(e,true);e.recycle(); SystemClock.sleep(90);
        }
        SystemClock.sleep(600);
    }
    private Rect find(String label){
        List<String> seen=new ArrayList<>();
        for(int attempt=0;attempt<15;attempt++){
            AccessibilityNodeInfo root=ui.getRootInActiveWindow();
            seen.clear();
            ArrayDeque<AccessibilityNodeInfo> queue=new ArrayDeque<>();
            if(root!=null)queue.add(root);
            while(!queue.isEmpty()){
                AccessibilityNodeInfo node=queue.remove();
                if(node.isVisibleToUser() && node.getText()!=null && !node.isPassword()){
                    String text=node.getText().toString();
                    seen.add(text);
                    if(text.equalsIgnoreCase(label) || (label.startsWith("~") && text.contains(label.substring(1)))){
                        Rect r=new Rect();node.getBoundsInScreen(r);
                        log("Found "+label+" at "+r);return r;
                    }
                }
                for(int j=0;j<node.getChildCount();j++){
                    AccessibilityNodeInfo child=node.getChild(j);if(child!=null)queue.add(child);
                }
            }
            SystemClock.sleep(400);
        }
        throw new AssertionError("Missing "+label+" in "+seen);
    }
    private void tap(String text){Rect r=find(text);touch(r.centerX(),r.centerY());}
    private void pill(){
        android.util.DisplayMetrics m=getContext().getResources().getDisplayMetrics();
        touch(m.widthPixels-Math.round(60*m.density),m.heightPixels/2);
        find("End session");
    }
    @Override public void onStart(){
        Bundle result=new Bundle();
        try{
            ui=getUiAutomation(UiAutomation.FLAG_DONT_SUPPRESS_ACCESSIBILITY_SERVICES);
            launch(APP,"dev.voiceflow.local.MainActivity");
            if(ai){
                aiTest();
                result.putString("stream","PASS AI provider, review, caption, rejection and disconnect\n");
                finish(Activity.RESULT_OK,result);return;
            }
            tap("~Screen controls");
            tap("Start session");
            launch(FIX,FIX+".Page");
            find("Orchard");
            pill();
            if(!ui.getRootInActiveWindow().findAccessibilityNodeInfosByText("DecoyPineapple").isEmpty())
                throw new AssertionError("Exposed a password");
            tap("Blueberry");
            SystemClock.sleep(600);
            find("Blueberry");
            pill();
            tap("Speak");
            find("scroll down");
            tap("Run");
            find("Meadow");
            pill();
            tap("Scroll up");
            find("Orchard");
            pill();
            tap("End session");
            find("Orchard");
            tap("Blueberry");
            find("Berry selected");
            result.putString("stream","PASS cross-app navigation and manual takeover\n");
            finish(Activity.RESULT_OK,result);
        }catch(Throwable e){
            result.putString("stream",android.util.Log.getStackTraceString(e));finish(Activity.RESULT_CANCELED,result);
        }
    }
}
