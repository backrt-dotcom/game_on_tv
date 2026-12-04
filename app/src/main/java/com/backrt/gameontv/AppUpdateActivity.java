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
import android.view.WindowManager;

/** TV-friendly app update UI. All requests use the single GitHub manifest. */
public final class AppUpdateActivity extends Activity {
    private TextView message;
    private TextView availableVersion;
    private TextView progressPercent;
    private Button action;
    private ProgressBar progress;
    private AppUpdateManifest offered;
    private boolean busy;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        buildUi();
        if (state!=null && state.getBoolean("game_base_waiting_install",false)) {
            try { offered=AppUpdater.saved(this);AppUpdater.verify(this,offered,AppUpdater.apk(this));
                showAvailable(offered.name);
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
        int width=Math.min(dp(620),getResources().getDisplayMetrics().widthPixels-dp(36));
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND);
        WindowManager.LayoutParams window=getWindow().getAttributes();
        window.dimAmount=0.72f;
        getWindow().setAttributes(window);
        FrameLayout backdrop=new FrameLayout(this);
        backdrop.setBackgroundColor(Color.TRANSPARENT);
        setContentView(backdrop);
        getWindow().setLayout(width,WindowManager.LayoutParams.WRAP_CONTENT);
        LinearLayout panel=new LinearLayout(this);
        panel.setOrientation(LinearLayout.VERTICAL);
        panel.setPadding(dp(30),dp(27),dp(30),dp(28));
        panel.setClipChildren(false);panel.setClipToPadding(false);
        GradientDrawable glass=new GradientDrawable(GradientDrawable.Orientation.TL_BR,
                new int[]{0xff213b4d,0xff102334,0xff0a1727});
        glass.setCornerRadius(dp(27));glass.setStroke(dp(2),0xff5a9aac);
        panel.setBackground(glass);panel.setElevation(dp(20));
        backdrop.addView(panel,new FrameLayout.LayoutParams(-1,-2));
        TextView overline=new TextView(this);
        overline.setText(R.string.game_base_update_overline);overline.setTextSize(12);
        overline.setLetterSpacing(.13f);overline.setTextColor(0xff8bdde7);
        panel.addView(overline);
        TextView title=new TextView(this);
        title.setText(R.string.game_base_update_title);title.setTextSize(30);
        title.setTypeface(null,android.graphics.Typeface.BOLD);title.setTextColor(Color.WHITE);
        LinearLayout.LayoutParams titleRow=new LinearLayout.LayoutParams(-1,-2);titleRow.topMargin=dp(10);
        panel.addView(title,titleRow);
        TextView current=new TextView(this);
        current.setText(getString(R.string.game_base_update_current,BuildConfig.VERSION_NAME));
        current.setTextSize(15);current.setTextColor(0xffb9cad5);
        LinearLayout.LayoutParams currentRow=new LinearLayout.LayoutParams(-1,-2);currentRow.topMargin=dp(7);
        panel.addView(current,currentRow);
        availableVersion=new TextView(this);
        availableVersion.setTextSize(16);availableVersion.setTextColor(0xff9cebd3);
        availableVersion.setVisibility(View.GONE);
        LinearLayout.LayoutParams versionRow=new LinearLayout.LayoutParams(-1,-2);versionRow.topMargin=dp(5);
        panel.addView(availableVersion,versionRow);
        View rule=new View(this);rule.setBackgroundColor(0x557fa5b5);
        LinearLayout.LayoutParams ruleRow=new LinearLayout.LayoutParams(-1,dp(1));ruleRow.topMargin=dp(19);
        panel.addView(rule,ruleRow);
        message=new TextView(this);message.setTextSize(18);message.setTextColor(Color.WHITE);
        message.setGravity(Gravity.CENTER_VERTICAL);message.setMinHeight(dp(70));
        panel.addView(message);
        progress=new ProgressBar(this,null,android.R.attr.progressBarStyleHorizontal);
        progress.setMax(100);progress.setVisibility(View.GONE);
        progress.setProgressTintList(android.content.res.ColorStateList.valueOf(0xff7ce3dc));
        panel.addView(progress,new LinearLayout.LayoutParams(-1,dp(7)));
        progressPercent=new TextView(this);progressPercent.setTextSize(13);
        progressPercent.setTextColor(0xffa9c8d4);progressPercent.setVisibility(View.GONE);
        LinearLayout.LayoutParams percentRow=new LinearLayout.LayoutParams(-1,-2);percentRow.topMargin=dp(8);
        panel.addView(progressPercent,percentRow);
        LinearLayout buttons=new LinearLayout(this);buttons.setClipChildren(false);buttons.setClipToPadding(false);
        LinearLayout.LayoutParams row=new LinearLayout.LayoutParams(-1,dp(56));row.topMargin=dp(22);
        panel.addView(buttons,row);
        Button back=button(R.string.game_base_module_back,false);
        back.setOnClickListener(v->finish());
        buttons.addView(back,new LinearLayout.LayoutParams(dp(130),-1));
        action=button(R.string.game_base_update_check,true);
        LinearLayout.LayoutParams primary=new LinearLayout.LayoutParams(0,-1,1);primary.leftMargin=dp(12);
        buttons.addView(action,primary);
        setFinishOnTouchOutside(true);
    }

    private Button button(int text, boolean primary) {
        Button button=new Button(this);button.setText(text);button.setAllCaps(false);button.setTextSize(16);
        button.setFocusableInTouchMode(true);
        GradientDrawable idle=new GradientDrawable();idle.setColor(primary?0xff69d4d6:0xff234052);
        idle.setCornerRadius(dp(16));idle.setStroke(dp(1),primary?0xffaaf6ef:0xff63889b);
        GradientDrawable focus=new GradientDrawable();focus.setColor(0xfff7fcff);
        focus.setCornerRadius(dp(16));focus.setStroke(dp(2),Color.WHITE);
        StateListDrawable state=new StateListDrawable();state.addState(new int[]{android.R.attr.state_focused},focus);state.addState(new int[]{},idle);button.setBackground(state);
        button.setTextColor(new android.content.res.ColorStateList(new int[][]{new int[]{android.R.attr.state_focused},new int[]{}},new int[]{0xff112332,primary?0xff102535:Color.WHITE}));
        button.setOnFocusChangeListener((v,focused)->v.animate().scaleX(focused?1.035f:1f).scaleY(focused?1.035f:1f).setDuration(140).start());
        return button;
    }

    private void showAvailable(String name) {
        availableVersion.setText(getString(R.string.game_base_update_target,name));
        availableVersion.setVisibility(View.VISIBLE);
    }

    private void check() {
        if(busy)return;busy=true;action.setEnabled(false);message.setText(R.string.game_base_update_checking);
        availableVersion.setVisibility(View.GONE);progress.setVisibility(View.GONE);progressPercent.setVisibility(View.GONE);
        RuntimeUpdates.IO.execute(()->{
            try {AppUpdateManifest release=AppUpdater.check(getApplicationContext());post(()->{
                busy=false;action.setEnabled(true);offered=release;
                if(release.version<=BuildConfig.VERSION_CODE) {
                    message.setText(R.string.game_base_update_latest);action.setText(R.string.game_base_update_check);action.setOnClickListener(v->check());
                }else{
                    showAvailable(release.name);
                    message.setText(getString(R.string.game_base_update_available,release.name));
                    action.setText(R.string.game_base_update_download);action.setOnClickListener(v->download());
                }action.requestFocus();
            });}catch(Exception error){post(()->error(R.string.game_base_update_unavailable));}
        });
    }

    private void download() {
        if(busy||offered==null)return;busy=true;action.setEnabled(false);progress.setProgress(0);progress.setVisibility(View.VISIBLE);
        progressPercent.setText("0%");progressPercent.setVisibility(View.VISIBLE);
        message.setText(R.string.game_base_update_downloading);
        AppUpdateManifest release=offered;
        RuntimeUpdates.IO.execute(()->{
            try {AppUpdater.download(getApplicationContext(),release,percent->post(()->{
                    progress.setProgress(percent);progressPercent.setText(percent+"%");}));
                post(()->{busy=false;progress.setVisibility(View.GONE);progressPercent.setVisibility(View.GONE);message.setText(R.string.game_base_update_ready);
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
    private void error(int text){busy=false;action.setEnabled(true);progress.setVisibility(View.GONE);progressPercent.setVisibility(View.GONE);message.setText(text);action.setText(R.string.game_base_module_retry);action.setOnClickListener(v->check());action.requestFocus();}
    private void post(Runnable run){runOnUiThread(()->{if(!isFinishing()&&!isDestroyed())run.run();});}
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
}
