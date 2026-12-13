package hu.routermanager;

import android.app.Activity;
import android.os.Bundle;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.content.SharedPreferences;
import android.security.keystore.KeyGenParameterSpec;
import android.security.keystore.KeyProperties;
import android.view.Gravity;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import android.util.Base64;

public class MainActivity extends Activity {
    private static final int BG=0xFF090E18, SURFACE=0xFF121C2B, SURFACE2=0xFF192638;
    private static final int TEXT=0xFFF2F6FC, MUTED=0xFF9BAEC4, BLUE=0xFF65B9FF, GREEN=0xFF55D6A0;
    private LinearLayout root;
    private String address="http://192.168.100.1";
    private EditText hostInput,userInput,passInput;
    private TextView status;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        address=load("host");
        if(address.isEmpty()) address="http://192.168.100.1";
        Window w=getWindow();
        w.setStatusBarColor(BG);
        w.setNavigationBarColor(BG);
        w.getDecorView().setSystemUiVisibility(0);
        showDashboard();
    }

    private GradientDrawable shape(int color,int radius) {
        GradientDrawable d=new GradientDrawable(); d.setColor(color); d.setCornerRadius(dp(radius)); return d;
    }
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    private TextView label(String value,int size,int color,boolean bold) {
        TextView t=new TextView(this); t.setText(value); t.setTextSize(size); t.setTextColor(color);
        if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);
        t.setIncludeFontPadding(false); return t;
    }
    private LinearLayout column(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h));}
    private void space(LinearLayout parent,int height){View v=new View(this);parent.addView(v,lp(1,height));}
    private LinearLayout card(){
        LinearLayout c=column(); c.setPadding(dp(18),dp(18),dp(18),dp(18)); c.setBackground(shape(SURFACE,22));
        LinearLayout.LayoutParams p=lp(-1,-2);p.bottomMargin=dp(12);c.setLayoutParams(p);return c;
    }
    private void base(String eyebrow,String title,String subtitle){
        root=column();root.setBackgroundColor(BG);root.setPadding(dp(20),dp(24),dp(20),dp(22));
        root.setClipToPadding(false);
        root.setOnApplyWindowInsetsListener((v,insets)->{
            int top=0,bottom=0;
            if(android.os.Build.VERSION.SDK_INT>=30){
                android.graphics.Insets bars=insets.getInsets(WindowInsets.Type.systemBars());
                top=bars.top;bottom=bars.bottom;
            }else{
                top=insets.getSystemWindowInsetTop();bottom=insets.getSystemWindowInsetBottom();
            }
            root.setPadding(dp(20),dp(24)+top,dp(20),dp(22)+bottom);
            return insets;
        });
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);
        scroll.setBackgroundColor(BG);scroll.addView(root);
        setContentView(scroll);
        TextView brand=label(eyebrow.toUpperCase(),11,BLUE,true);brand.setLetterSpacing(.16f);root.addView(brand);
        space(root,9);
        root.addView(label(title,30,TEXT,true));
        space(root,7);
        TextView sub=label(subtitle,14,MUTED,false);sub.setLineSpacing(dp(3),1f);root.addView(sub);
        space(root,22);
        root.requestApplyInsets();
    }
    private void sectionTitle(LinearLayout parent,String title,String trailing){
        LinearLayout r=row();r.addView(label(title,17,TEXT,true));
        if(trailing!=null&&!trailing.isEmpty()){View s=new View(this);r.addView(s,new LinearLayout.LayoutParams(0,1,1));r.addView(label(trailing,12,BLUE,true));}
        parent.addView(r);
    }
    private void pill(LinearLayout parent,String value,int color){
        TextView t=label("●  "+value,11,color,true);t.setPadding(dp(10),dp(7),dp(10),dp(7));t.setBackground(shape(0x223EBD91,30));parent.addView(t);
    }
    private void showDashboard(){
        base("HUAWEI  /  NETWORK","Router Manager","HG8147X6  ·  Otthoni hálózat");
        LinearLayout hero=card();
        LinearLayout top=row();top.addView(label("ROUTER ÁLLAPOTA",11,MUTED,true));
        View spacer=new View(this);top.addView(spacer,new LinearLayout.LayoutParams(0,1,1));
        pill(top,"NINCS KAPCSOLAT",0xFFFFC46B);hero.addView(top);
        space(hero,18);
        hero.addView(label("Még nincs összekapcsolva",21,TEXT,true));
        space(hero,7);
        TextView detail=label("A kezelőfelület elérhetőségét és a router API-ját az otthoni hálózaton tudjuk ellenőrizni.",13,MUTED,false);
        detail.setLineSpacing(dp(4),1f);hero.addView(detail);
        space(hero,18);
        addAction(hero,"Router kapcsolat beállítása","Helyi cím · bejelentkezési adatok",v->showSettings(),true);
        root.addView(hero);

        sectionTitle(root,"Hálózati áttekintés","ÉLŐ ADATOK KÉSŐBB");
        space(root,10);
        LinearLayout metrics=row();
        metrics.addView(metric("↓","LETÖLTÉS","— Mbps",BLUE),new LinearLayout.LayoutParams(0,-2,1));
        View gap=new View(this);metrics.addView(gap,lp(10,1));
        metrics.addView(metric("↑","FELTÖLTÉS","— Mbps",GREEN),new LinearLayout.LayoutParams(0,-2,1));
        root.addView(metrics);
        space(root,10);

        LinearLayout devices=card();
        sectionTitle(devices,"Csatlakoztatott eszközök","—");
        space(devices,9);
        devices.addView(label("Az eszközlista még nincs lekérdezve",14,TEXT,true));
        space(devices,5);
        devices.addView(label("A klienslista, a csatlakozási idő és a tiltás funkció a firmware API-jának feltérképezése után kapcsolható be.",12,MUTED,false));
        root.addView(devices);

        LinearLayout quick=card();sectionTitle(quick,"Gyorselérés",null);space(quick,8);
        addAction(quick,"Eszközök kezelése","Csatlakozott kliensek és hozzáférés",v->showDevices(),false);
        addAction(quick,"Hálózati statisztikák","Forgalom és sebességgrafikonok",v->showStats(),false);
        addAction(quick,"Router beállításai","Kapcsolat és biztonság",v->showSettings(),false);
        root.addView(quick);
        space(root,4);
        root.addView(label("Huawei Router Manager  ·  Preview 0.2.0",11,0xFF71839A,false));
    }
    private LinearLayout metric(String icon,String title,String value,int accent){
        LinearLayout c=card();c.setPadding(dp(15),dp(16),dp(15),dp(16));
        TextView i=label(icon,20,accent,true);c.addView(i);space(c,12);
        c.addView(label(title,10,MUTED,true));space(c,5);c.addView(label(value,21,TEXT,true));return c;
    }
    private void addAction(LinearLayout parent,String title,String subtitle,View.OnClickListener click,boolean primary){
        LinearLayout item=row();item.setPadding(dp(14),dp(13),dp(12),dp(13));
        item.setBackground(shape(primary?0xFF1C4262:SURFACE2,16));item.setClickable(true);item.setFocusable(true);item.setOnClickListener(click);
        LinearLayout words=column();words.addView(label(title,14,TEXT,true));space(words,4);words.addView(label(subtitle,11,MUTED,false));
        item.addView(words,new LinearLayout.LayoutParams(0,-2,1));
        TextView arrow=label("›",27,primary?BLUE:MUTED,false);item.addView(arrow);
        LinearLayout.LayoutParams p=lp(-1,-2);p.bottomMargin=dp(8);parent.addView(item,p);
    }
    private EditText field(String hint,String value,boolean password){
        EditText e=new EditText(this);e.setSingleLine(true);e.setText(value);e.setHint(hint);e.setTextColor(TEXT);e.setHintTextColor(0xFF71839A);
        e.setTextSize(15);e.setPadding(dp(14),dp(12),dp(14),dp(12));e.setBackground(shape(SURFACE2,14));
        if(password)e.setInputType(129);return e;
    }
    private void fieldBlock(LinearLayout parent,String title,EditText field){
        parent.addView(label(title,12,MUTED,true));space(parent,7);parent.addView(field);space(parent,16);
    }
    private void showSettings(){
        base("CONNECTION  /  SECURITY","Kapcsolat","Add meg a router helyi címét és a belépési adatait.");
        LinearLayout c=card();
        hostInput=field("http://192.168.100.1",address,false);
        userInput=field("Felhasználónév",load("username"),false);
        passInput=field("Jelszó",decrypt(load("secret")),true);
        fieldBlock(c,"ROUTER CÍME",hostInput);fieldBlock(c,"FELHASZNÁLÓNÉV",userInput);fieldBlock(c,"JELSZÓ",passInput);
        TextView note=label("A jelszó titkosítva, az Android Keystore által védett kulccsal tárolódik ezen a telefonon. Nem kerül a GitHubra.",12,MUTED,false);
        note.setLineSpacing(dp(3),1f);c.addView(note);space(c,14);
        addAction(c,"Beállítások mentése","Helyi, titkosított tárolás",v->{
            address=hostInput.getText().toString().trim();
            if(address.isEmpty()){toast("Add meg a router címét.");return;}
            save("host",address);save("username",userInput.getText().toString());save("secret",encrypt(passInput.getText().toString()));
            toast("Beállítások mentve.");},true);
        addAction(c,"Kapcsolat ellenőrzése","Csak a webes felület elérhetőségét vizsgálja",v->probe(),false);
        status=label("A teszt nem jelentkezik be, és nem módosít routerbeállítást.",12,MUTED,false);c.addView(status);
        root.addView(c);
        addAction(root,"Vissza a főoldalra","",v->showDashboard(),false);
    }
    private void probe(){
        address=hostInput.getText().toString().trim();status.setText("Kapcsolat ellenőrzése…");
        new Thread(()->{
            String result;
            try{
                URL u=new URL(address);HttpURLConnection con=(HttpURLConnection)u.openConnection();
                con.setConnectTimeout(5000);con.setReadTimeout(5000);con.setRequestMethod("GET");
                int code=con.getResponseCode();result="A webes felület válaszol. HTTP "+code+". A belépési/API protokoll még nincs azonosítva.";con.disconnect();
            }catch(Exception e){result="Nem érhető el: "+e.getClass().getSimpleName()+" – "+e.getMessage();}
            final String message=result;runOnUiThread(()->status.setText(message));
        }).start();
    }
    private void showDevices(){
        base("NETWORK  /  CLIENTS","Eszközök","A routerhez csatlakozó kliensek áttekintése.");
        LinearLayout c=card();pill(c,"API FELDERÍTÉS SZÜKSÉGES",0xFFFFC46B);space(c,16);
        c.addView(label("Még nincs eszközadat",19,TEXT,true));space(c,7);
        c.addView(label("A HG8147X6 firmware-ének klienslistázó és hozzáférés-vezérlő API-ját az otthoni hálózaton kell feltérképezni. Nem jelenítünk meg kitalált eszközöket.",13,MUTED,false));
        root.addView(c);addAction(root,"Vissza","",v->showDashboard(),false);
    }
    private void showStats(){
        base("NETWORK  /  ANALYTICS","Statisztikák","Forgalom és hálózati teljesítmény.");
        LinearLayout c=card();pill(c,"MÉRÉSI ADATOKRA VÁR",0xFFFFC46B);space(c,16);
        c.addView(label("Még nincs mérési adat",19,TEXT,true));space(c,7);
        c.addView(label("A valós idejű WAN/LAN számlálók és az eszközönkénti sebesség csak akkor jeleníthető meg, ha a router firmware-e hozzáférést biztosít ezekhez.",13,MUTED,false));
        root.addView(c);addAction(root,"Vissza","",v->showDashboard(),false);
    }
    private void toast(String s){Toast.makeText(this,s,Toast.LENGTH_LONG).show();}
    private SharedPreferences prefs(){return getSharedPreferences("router",MODE_PRIVATE);}
    private String load(String k){return prefs().getString(k,"");}
    private void save(String k,String v){prefs().edit().putString(k,v).apply();}
    private SecretKey key() throws Exception{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);
        if(ks.containsAlias("router_key"))return (SecretKey)ks.getKey("router_key",null);
        KeyGenerator kg=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        kg.init(new KeyGenParameterSpec.Builder("router_key",KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());
        return kg.generateKey();
    }
    private String encrypt(String s){
        if(s.isEmpty())return "";
        try{Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key());byte[] enc=c.doFinal(s.getBytes(StandardCharsets.UTF_8));
            byte[] iv=c.getIV(),all=new byte[iv.length+enc.length];System.arraycopy(iv,0,all,0,iv.length);System.arraycopy(enc,0,all,iv.length,enc.length);return Base64.encodeToString(all,Base64.NO_WRAP);
        }catch(Exception e){return "";}
    }
    private String decrypt(String s){
        if(s.isEmpty())return "";
        try{byte[] all=Base64.decode(s,Base64.NO_WRAP),iv=new byte[12],enc=new byte[all.length-12];System.arraycopy(all,0,iv,0,12);System.arraycopy(all,12,enc,0,enc.length);
            Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,iv));return new String(c.doFinal(enc),StandardCharsets.UTF_8);
        }catch(Exception e){return "";}
    }
}
