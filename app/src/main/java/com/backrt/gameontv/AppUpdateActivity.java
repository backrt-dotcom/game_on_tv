package com.backrt.gameontv;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.Gravity;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;

/** TV-friendly app update UI. All requests use the single GitHub manifest. */
public final class AppUpdateActivity extends Activity {
    private TextView message;
    private Button action;
    private ProgressBar progress;
    private AppUpdateManifest offered;
    private boolean busy;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        buildUi();
        if (state!=null && state.getBoolean("game_base_waiting_install",false)) {
            try { offered=AppUpdater.saved(this);AppUpdater.verify(this,offered,AppUpdater.apk(this));
                message.setText(R.string.game_base_update_ready);action.setText(R.string.game_base_update_install);
                action.setOnClickListener(v->install());action.requestFocus();return;
            } catch(Exception invalid) { /* Recheck GitHub rather than using an invalid cached APK. */ }
        }
        check();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        out.putBoolean("game_base_waiting_install",offered!=null && AppUpdater.apk(this).isFile());
        super.onSaveInstanceState(out);
    }

    private void buildUi() {
        FrameLayout backdrop=new FrameLayout(this);backdrop.setBackgroundColor(0xff09111f);setContentView(backdrop);
        LinearLayout panel=new LinearLayout(this);panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(32),dp(28),dp(32),dp(28));panel.setClipChildren(false);panel.setClipToPadding(false);
        GradientDrawable glass=new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,new int[]{0xff334454,0xff14202d});
        glass.setCornerRadius(dp(26));glass.setStroke(dp(1),0x88ffffff);panel.setBackground(glass);
        backdrop.addView(panel,new FrameLayout.LayoutParams(Math.min(dp(640),getResources().getDisplayMetrics().widthPixels-dp(48)),-2,Gravity.CENTER));
        TextView title=new TextView(this);title.setText(R.string.game_base_update_title);title.setTextSize(28);title.setTextColor(Color.WHITE);panel.addView(title);
        TextView current=new TextView(this);current.setText(getString(R.string.game_base_update_current,BuildConfig.VERSION_NAME));current.setTextSize(15);current.setTextColor(0xffaebfce);current.setPadding(0,dp(10),0,dp(18));panel.addView(current);
        message=new TextView(this);message.setTextSize(18);message.setTextColor(Color.WHITE);message.setMinHeight(dp(65));panel.addView(message);
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);progress.setMax(100);progress.setVisibility(View.GONE);panel.addView(progress,new LinearLayout.LayoutParams(-1,dp(8)));
        LinearLayout buttons=new LinearLayout(this);buttons.setClipChildren(false);buttons.setClipToPadding(false);
        LinearLayout.LayoutParams row=new LinearLayout.LayoutParams(-1,dp(54));row.topMargin=dp(22);panel.addView(buttons,row);
        Button back=button(R.string.game_base_module_back);back.setOnClickListener(v->finish());buttons.addView(back,new LinearLayout.LayoutParams(dp(140),-1));
        action=button(R.string.game_base_update_check);LinearLayout.LayoutParams primary=new LinearLayout.LayoutParams(0,-1,1);primary.leftMargin=dp(12);buttons.addView(action,primary);
    }

    private Button button(int text) {
        Button button=new Button(this);button.setText(text);button.setAllCaps(false);button.setTextSize(16);
        GradientDrawable idle=new GradientDrawable();idle.setColor(0x664d6476);idle.setCornerRadius(dp(16));
        GradientDrawable focus=new GradientDrawable();focus.setColor(0xfff4f7fa);focus.setCornerRadius(dp(16));
        StateListDrawable state=new StateListDrawable();state.addState(new int[]{android.R.attr.state_focused},focus);state.addState(new int[]{},idle);button.setBackground(state);
        button.setTextColor(new android.content.res.ColorStateList(new int[][]{new int[]{android.R.attr.state_focused},new int[]{}},new int[]{0xff111923,Color.WHITE}));
        button.setOnFocusChangeListener((v,focused)->v.animate().scaleX(focused?1.035f:1f).scaleY(focused?1.035f:1f).setDuration(140).start());
        return button;
    }

    private void check() {
        if(busy)return;busy=true;action.setEnabled(false);message.setText(R.string.game_base_update_checking);progress.setVisibility(View.GONE);
        RuntimeUpdates.IO.execute(()->{
            try {AppUpdateManifest release=AppUpdater.check(getApplicationContext());post(()->{
                busy=false;action.setEnabled(true);offered=release;
                if(release.version<=BuildConfig.VERSION_CODE) {
                    message.setText(R.string.game_base_update_latest);action.setText(R.string.game_base_update_check);action.setOnClickListener(v->check());
                }else{
                    message.setText(getString(R.string.game_base_update_available,release.name));
                    action.setText(R.string.game_base_update_download);action.setOnClickListener(v->download());
                }action.requestFocus();
            });}catch(Exception error){post(()->error(R.string.game_base_update_unavailable));}
        });
    }

    private void download() {
        if(busy||offered==null)return;busy=true;action.setEnabled(false);progress.setProgress(0);progress.setVisibility(View.VISIBLE);message.setText(R.string.game_base_update_downloading);
        AppUpdateManifest release=offered;
        RuntimeUpdates.IO.execute(()->{
            try {AppUpdater.download(getApplicationContext(),release,percent->post(()->progress.setProgress(percent)));
                post(()->{busy=false;progress.setVisibility(View.GONE);message.setText(R.string.game_base_update_ready);
                    action.setEnabled(true);action.setText(R.string.game_base_update_install);action.setOnClickListener(v->install());action.requestFocus();});
            }catch(Exception failed){post(()->error(R.string.game_base_update_failed));}
        });
    }

    private void install() {
        try {
            // Verify again after permission settings or process recreation.
            AppUpdateManifest manifest=AppUpdater.saved(this);AppUpdater.verify(this,manifest,AppUpdater.apk(this));
            if(Build.VERSION.SDK_INT>=26&&!getPackageManager().canRequestPackageInstalls()){
                startActivityForResult(new Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,Uri.parse("package:"+getPackageName())),42);return;
            }
            Uri uri=Uri.parse("content://"+getPackageName()+".updates/app.apk");
            Intent installer=new Intent(Intent.ACTION_VIEW).setDataAndType(uri,"application/vnd.android.package-archive")
                    .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
            installer.setClipData(android.content.ClipData.newRawUri("gameontv.apk",uri));
            startActivity(installer);
        }catch(Exception unavailable){error(R.string.game_base_update_install_failed);}
    }

    @Override protected void onActivityResult(int request,int result,Intent data){
        super.onActivityResult(request,result,data);
        if(request==42 && Build.VERSION.SDK_INT>=26 && getPackageManager().canRequestPackageInstalls())install();
    }
    private void error(int text){busy=false;action.setEnabled(true);progress.setVisibility(View.GONE);message.setText(text);action.setText(R.string.game_base_module_retry);action.setOnClickListener(v->check());action.requestFocus();}
    private void post(Runnable run){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())run.run();});}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
}
