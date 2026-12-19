package ru.swipecontrol.diagnostics;

import android.app.Activity;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.hardware.display.DisplayManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.util.DisplayMetrics;
import android.view.Display;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.TreeMap;

public final class MainActivity extends Activity {
    private static final int EXPORT_CODE=200;
    private static final int ORANGE=0xffff922b, MUTED=0xffa9b5c5;
    private TextView reportView, summaryView;
    private String report="";

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        LinearLayout root=new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(dp(18),dp(12),dp(18),dp(12));
        root.setBackgroundColor(0xff10151d);
        TextView heading=text("Диагностика дисплеев",26,Color.WHITE);
        heading.setTypeface(null,Typeface.BOLD);
        root.addView(heading);
        root.addView(text("Changan CS75 Plus · чтение данных системы",15,MUTED));
        summaryView=text("",17,ORANGE);root.addView(summaryView);
        LinearLayout buttons=new LinearLayout(this);
        buttons.setOrientation(LinearLayout.HORIZONTAL);
        addButton(buttons,"Обновить",()->refresh());
        addButton(buttons,"Копировать",()->copyReport());
        addButton(buttons,"Сохранить TXT",()->exportReport());
        root.addView(buttons);
        ScrollView scroll=new ScrollView(this);
        scroll.setFillViewport(true);
        reportView=text("",15,Color.WHITE);
        reportView.setTypeface(Typeface.MONOSPACE);
        reportView.setTextIsSelectable(true);
        reportView.setPadding(dp(4),dp(8),dp(4),dp(16));
        scroll.addView(reportView,new ScrollView.LayoutParams(-1,-2));
        root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1));
        root.addView(text("Нет фоновой службы и перехвата касаний. Отчёт не отправляется автоматически.",13,MUTED));
        setContentView(root);
        refresh();
    }
    private int dp(int n){return Math.round(n*getResources().getDisplayMetrics().density);}
    private TextView text(String value,int sp,int color){
        TextView t=new TextView(this);t.setText(value);t.setTextSize(sp);t.setTextColor(color);return t;
    }
    private void addButton(LinearLayout layout,String label,Runnable action){
        Button b=new Button(this);b.setText(label);b.setTextSize(15);b.setAllCaps(false);
        b.setMinHeight(dp(52));b.setOnClickListener(v->action.run());
        LinearLayout.LayoutParams lp=new LinearLayout.LayoutParams(0,-2,1);
        lp.setMargins(dp(2),dp(5),dp(2),dp(5));layout.addView(b,lp);
    }
    private void refresh(){
        StringBuilder b=new StringBuilder("SWIPE CONTROL — ДИАГНОСТИКА 1.0.0\n");
        section(b,"СИСТЕМА");
        line(b,"Android",Build.VERSION.RELEASE);
        line(b,"API level",Build.VERSION.SDK_INT);
        line(b,"Производитель",Build.MANUFACTURER);
        line(b,"Бренд",Build.BRAND);
        line(b,"Модель",Build.MODEL);
        line(b,"Устройство",Build.DEVICE);
        line(b,"Продукт",Build.PRODUCT);
        line(b,"Плата",Build.BOARD);
        line(b,"Hardware",Build.HARDWARE);
        line(b,"Build ID",Build.ID);
        line(b,"Номер сборки",Build.DISPLAY);
        line(b,"Incremental",Build.VERSION.INCREMENTAL);
        line(b,"Security patch",Build.VERSION.SECURITY_PATCH);
        line(b,"Fingerprint",Build.FINGERPRINT);
        line(b,"ABI",Arrays.toString(Build.SUPPORTED_ABIS));
        section(b,"ВОЗМОЖНОСТИ ПЛАТФОРМЫ");
        PackageManager pm=getPackageManager();
        line(b,"Android Automotive",yes(pm.hasSystemFeature("android.hardware.type.automotive")));
        line(b,"Запуск Activity на вторичном дисплее",yes(pm.hasSystemFeature("android.software.activities_on_secondary_displays")));
        line(b,"Touchscreen",yes(pm.hasSystemFeature("android.hardware.touchscreen")));
        line(b,"Multitouch",yes(pm.hasSystemFeature("android.hardware.touchscreen.multitouch")));
        line(b,"Multitouch distinct",yes(pm.hasSystemFeature("android.hardware.touchscreen.multitouch.distinct")));
        line(b,"Multitouch jazzhand",yes(pm.hasSystemFeature("android.hardware.touchscreen.multitouch.jazzhand")));
        section(b,"ДИСПЛЕИ");
        int count=0;
        try{
            DisplayManager dm=(DisplayManager)getSystemService(Context.DISPLAY_SERVICE);
            if(dm==null)throw new IllegalStateException("DisplayManager отсутствует");
            TreeMap<Integer,Display> visible=new TreeMap<>();
            HashSet<Integer> presentations=new HashSet<>();
            for(Display d:dm.getDisplays())visible.put(d.getDisplayId(),d);
            for(Display d:dm.getDisplays(DisplayManager.DISPLAY_CATEGORY_PRESENTATION)){
                presentations.add(d.getDisplayId());visible.put(d.getDisplayId(),d);
            }
            count=visible.size();
            line(b,"Доступно приложению",count);
            line(b,"Дисплей текущего окна",getWindowManager().getDefaultDisplay().getDisplayId());
            line(b,"Дисплеи презентаций",presentations.size());
            for(Display d:visible.values()){
                b.append("\n#").append(d.getDisplayId()).append(" — ").append(d.getName()).append("\n");
                try{
                    DisplayMetrics metrics=new DisplayMetrics();d.getRealMetrics(metrics);
                    Display.Mode mode=d.getMode();
                    line(b,"Размер режима",mode.getPhysicalWidth()+" × "+mode.getPhysicalHeight()+" px");
                    line(b,"Логическое разрешение",metrics.widthPixels+" × "+metrics.heightPixels+" px");
                    line(b,"Частота",String.format(Locale.US,"%.2f Hz",mode.getRefreshRate()));
                    line(b,"Density DPI",metrics.densityDpi);
                    line(b,"Rotation",d.getRotation()*90+"°");
                    int flags=d.getFlags();
                    line(b,"Flags",String.format(Locale.US,"0x%08X",flags));
                    line(b,"Private",yes((flags&Display.FLAG_PRIVATE)!=0));
                    line(b,"Presentation",yes(presentations.contains(d.getDisplayId())));
                    line(b,"Secure",yes((flags&Display.FLAG_SECURE)!=0));
                    line(b,"State",displayState(d.getState()));
                    line(b,"Valid",yes(d.isValid()));
                }catch(RuntimeException e){line(b,"Ошибка чтения",e.getClass().getSimpleName());}
            }
        }catch(RuntimeException e){line(b,"Ошибка чтения дисплеев",e.getClass().getSimpleName());}
        section(b,"УСТРОЙСТВА ВВОДА (БЕЗ СОБЫТИЙ КАСАНИЯ)");
        try{
            int n=0;
            for(int id:InputDevice.getDeviceIds()){
                InputDevice device=InputDevice.getDevice(id);
                if(device==null || !device.supportsSource(InputDevice.SOURCE_TOUCHSCREEN)) continue;
                n++;
                line(b,"Сенсор "+n,device.getName());
                line(b,"  Sources",String.format(Locale.US,"0x%08X",device.getSources()));
                line(b,"  Virtual",yes(device.isVirtual()));
            }
            line(b,"Обнаружено сенсорных устройств",n);
        }catch(RuntimeException e){line(b,"Ошибка чтения",e.getClass().getSimpleName());}
        b.append("\nПримечание: это только доступные обычному APK данные. Другие экраны могут существовать, но быть скрыты прошивкой. Перемещение чужих Activity и привязка физических дисплеев к ID этим отчётом не подтверждаются.\n");
        report=b.toString();reportView.setText(report);
        summaryView.setText("Android "+Build.VERSION.RELEASE+" / API "+Build.VERSION.SDK_INT+" · дисплеев доступно: "+count);
    }
    private static void line(StringBuilder b,String key,Object value){b.append(key).append(": ").append(value==null?"—":value).append('\n');}
    private static void section(StringBuilder b,String title){b.append("\n=== ").append(title).append(" ===\n");}
    private static String yes(boolean value){return value?"да":"нет";}
    private static String displayState(int state){
        switch(state){case Display.STATE_ON:return "ON";case Display.STATE_OFF:return "OFF";case Display.STATE_DOZE:return "DOZE";case Display.STATE_DOZE_SUSPEND:return "DOZE_SUSPEND";default:return "STATE_"+state;}
    }
    private void copyReport(){
        ClipboardManager clipboard=(ClipboardManager)getSystemService(Context.CLIPBOARD_SERVICE);
        if(clipboard==null){Toast.makeText(this,"Буфер обмена недоступен",Toast.LENGTH_SHORT).show();return;}
        clipboard.setPrimaryClip(ClipData.newPlainText("Диагностика дисплеев",report));
        Toast.makeText(this,"Отчёт скопирован",Toast.LENGTH_SHORT).show();
    }
    private void exportReport(){
        Intent intent=new Intent(Intent.ACTION_CREATE_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("text/plain");intent.putExtra(Intent.EXTRA_TITLE,"changan-display-report.txt");
        try{startActivityForResult(intent,EXPORT_CODE);}
        catch(android.content.ActivityNotFoundException ex){Toast.makeText(this,"Файловый менеджер недоступен. Используйте «Копировать».",Toast.LENGTH_LONG).show();}
    }
    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data){
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode!=EXPORT_CODE || resultCode!=RESULT_OK || data==null)return;
        Uri uri=data.getData();if(uri==null)return;
        try(OutputStream out=getContentResolver().openOutputStream(uri,"wt")){
            if(out==null)throw new java.io.IOException("No stream");
            out.write(report.getBytes(StandardCharsets.UTF_8));
            Toast.makeText(this,"Отчёт сохранён",Toast.LENGTH_SHORT).show();
        }catch(Exception e){Toast.makeText(this,"Не удалось сохранить: "+e.getClass().getSimpleName(),Toast.LENGTH_LONG).show();}
    }
}
