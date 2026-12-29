package dev.voiceflow.local;

import android.accessibilityservice.AccessibilityService;
import android.app.KeyguardManager;
import android.content.Intent;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.os.*;
import android.view.*;
import android.view.accessibility.*;
import android.widget.TextView;
import java.util.*;

/** Opt-in, single-step navigation. No event text, screenshots, gestures or automated clicks. */
public final class ScreenService extends AccessibilityService {
    static ScreenService connected;
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final Runnable timeout = this::end;
    private WindowManager wm;
    private TextView pill;
    private View marker;
    private int serial, windowId;
    private String target;
    private long until;
    private boolean busy;
    private final List<String> labels = new ArrayList<>();
    ScreenPanel panel;

    @Override protected void onServiceConnected(){
        connected=this;
        wm=getSystemService(WindowManager.class);
    }
    @Override public void onAccessibilityEvent(AccessibilityEvent event){
        if(pill!=null && locked())end();
    }
    @Override public void onInterrupt(){end();}
    @Override public void onDestroy(){
        end();
        if(connected==this)connected=null;
        super.onDestroy();
    }
    private boolean locked(){return getSystemService(KeyguardManager.class).isKeyguardLocked();}
    boolean running(){return pill!=null && SystemClock.elapsedRealtime()<until;}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private WindowManager.LayoutParams params(int width,int height,int extra){
        return new WindowManager.LayoutParams(width,height,
            WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | extra,PixelFormat.TRANSLUCENT);
    }
    boolean begin(){
        end();
        if(connected!=this || locked())return false;
        TextView v=new TextView(this);
        GradientDrawable bg=new GradientDrawable();
        bg.setColor(0xffc1f77a); bg.setCornerRadius(dp(26));
        bg.setStroke(dp(2),0xff142820);
        v.setBackground(bg); v.setTextColor(0xff101918); v.setTextSize(15);
        v.setTypeface(Typeface.DEFAULT_BOLD); v.setGravity(Gravity.CENTER);
        v.setText("▂▅▃  Voice"); v.setContentDescription("Open screen controls");
        v.setElevation(dp(6)); v.setOnClickListener(view->open());
        WindowManager.LayoutParams p=params(dp(108),dp(50),0);
        p.gravity=Gravity.CENTER_VERTICAL|Gravity.RIGHT; p.x=dp(10);
        v.setOnLongClickListener(view->{
            p.gravity=Gravity.CENTER_VERTICAL|((p.gravity&Gravity.RIGHT)==Gravity.RIGHT?Gravity.LEFT:Gravity.RIGHT);
            wm.updateViewLayout(view,p);
            return true;
        });
        try{wm.addView(v,p);}catch(RuntimeException unavailable){return false;}
        pill=v;
        until=SystemClock.elapsedRealtime()+600000;
        ui.postDelayed(timeout,600000);
        return true;
    }
    void end(){
        serial++;
        ui.removeCallbacksAndMessages(null);
        clearMarker();
        if(pill!=null)wm.removeViewImmediate(pill);
        pill=null; target=null; labels.clear(); busy=false;
        if(panel!=null){ panel.finish(); panel=null; }
    }
    private void clearMarker(){
        if(marker!=null)wm.removeViewImmediate(marker);
        marker=null;
    }
    private void hint(String text){
        if(pill==null)return;
        pill.setVisibility(View.VISIBLE); pill.setText(text);
        busy=false;
        int id=serial;
        ui.postDelayed(()->{if(id==serial && pill!=null)pill.setText("▂▅▃  Voice");},2500);
    }
    private void open(){
        if(!running() || locked()){end(); return;}
        if(busy)return;
        clearMarker();
        serial++; busy=true; labels.clear();
        pill.setVisibility(View.INVISIBLE);
        ui.postDelayed(()->{
            if(!running() || locked()){end();return;}
            AccessibilityNodeInfo root=getRootInActiveWindow();
            target=root==null || root.getPackageName()==null ? "" : root.getPackageName().toString();
            if(target.isEmpty() || target.equals(getPackageName()) || target.equals("android")
                || target.equals("com.android.systemui") || target.contains("permissioncontroller")
                || target.equals("com.android.settings")){
                target="";
            }else{
                windowId=root.getWindowId();
                inspect(root,null);
            }
            try{
                startActivity(new Intent(this,ScreenPanel.class)
                    .setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK)
                    .putExtra("session",serial));
            }catch(RuntimeException unavailable){hint("Try again");}
        },150);
    }
    boolean valid(int id){return id==serial && running() && !locked();}
    String appName(){
        if(target==null || target.isEmpty())return "Switch to an app";
        try{return getPackageManager().getApplicationLabel(getPackageManager().getApplicationInfo(target,0)).toString();}
        catch(Exception missing){return target;}
    }
    List<String> controls(){return new ArrayList<>(labels);}
    void close(int id,String action,String label){
        if(id!=serial)return;
        labels.clear(); panel=null;
        if(!valid(id) || action.equals("stop")){end();return;}
        if(action.isEmpty()){hint("▂▅▃  Voice");return;}
        if(target==null || target.isEmpty()){hint("No app");return;}
        ui.postDelayed(()->act(id,action,label,0),350);
    }
    private void act(int id,String action,String label,int tries){
        if(!valid(id)){if(id==serial)end();return;}
        AccessibilityNodeInfo root=getRootInActiveWindow();
        if(root==null || getPackageName().contentEquals(String.valueOf(root.getPackageName()))){
            if(tries<5){ui.postDelayed(()->act(id,action,label,tries+1),150);return;}
        }
        if(root==null || windowId!=root.getWindowId() || !target.equals(String.valueOf(root.getPackageName()))){
            hint("App changed");return;
        }
        if(action.equals("back")){
            hint(performGlobalAction(GLOBAL_ACTION_BACK)?"Back":"Unavailable");return;
        }
        Result result=inspect(root,label);
        if(action.equals("find")){
            if(result.matches==1){highlight(result.bounds);hint("Found");}
            else hint(result.matches==0?"Not visible":"Several found");
            return;
        }
        int direction=action.equals("down")?AccessibilityNodeInfo.ACTION_SCROLL_FORWARD:
                AccessibilityNodeInfo.ACTION_SCROLL_BACKWARD;
        if(result.scrolls.size()!=1){hint(result.scrolls.isEmpty()?"No scroll":"Scroll by hand");return;}
        hint(result.scrolls.get(0).performAction(direction)?"Scroll sent":"At edge");
    }
    private static final class Result {
        final List<AccessibilityNodeInfo> scrolls=new ArrayList<>();
        final Rect bounds=new Rect();
        int matches;
    }
    private Result inspect(AccessibilityNodeInfo root,String wanted){
        Result result=new Result();
        ArrayDeque<AccessibilityNodeInfo> queue=new ArrayDeque<>();
        queue.add(root);
        for(int i=0;i<300 && !queue.isEmpty();i++){
            AccessibilityNodeInfo n=queue.remove();
            if(n.isPassword() || n.isEditable() || (Build.VERSION.SDK_INT>=34 && n.isAccessibilityDataSensitive()))continue;
            if(n.isVisibleToUser() && target.equals(String.valueOf(n.getPackageName()))){
                if(n.isScrollable() && n.isEnabled())result.scrolls.add(n);
                CharSequence name=n.getContentDescription();
                if(name==null || name.length()==0)name=n.getText();
                if(name!=null && name.length()<=80){
                    String text=name.toString().trim();
                    if(!text.isEmpty() && wanted==null && n.isClickable() && n.isEnabled()
                            && labels.size()<8 && !labels.contains(text))labels.add(text);
                    if(wanted!=null && !text.isEmpty() && ScreenCommand.normalize(wanted).equals(ScreenCommand.normalize(text))){
                        result.matches++; n.getBoundsInScreen(result.bounds);
                    }
                }
            }
            for(int j=0;j<n.getChildCount() && queue.size()+i<300;j++){
                AccessibilityNodeInfo child=n.getChild(j);
                if(child!=null)queue.add(child);
            }
        }
        return result;
    }
    private void highlight(Rect r){
        clearMarker();
        View frame=new View(this);
        GradientDrawable shape=new GradientDrawable(); shape.setCornerRadius(dp(10));
        shape.setStroke(dp(4),0xff00b886);shape.setColor(0x2200b886);frame.setBackground(shape);
        WindowManager.LayoutParams p=params(Math.max(r.width(),dp(16)),Math.max(r.height(),dp(16)),
            WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE|WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN);
        p.gravity=Gravity.LEFT|Gravity.TOP;p.x=r.left;p.y=r.top;
        try{wm.addView(frame,p);marker=frame;}catch(RuntimeException ignored){hint("No outline");}
        ui.postDelayed(this::clearMarker,2200);
    }
}
