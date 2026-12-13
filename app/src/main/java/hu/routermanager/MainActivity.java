package hu.routermanager;

import android.animation.*;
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
import android.view.animation.DecelerateInterpolator;
import android.widget.*;
import java.net.HttpURLConnection;
import java.net.URL;
import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.nio.charset.StandardCharsets;
import java.security.KeyStore;
import javax.crypto.Cipher;
import javax.crypto.KeyGenerator;
import javax.crypto.SecretKey;
import javax.crypto.spec.GCMParameterSpec;
import android.util.Base64;
import javax.net.ssl.*;
import java.security.MessageDigest;
import java.security.cert.X509Certificate;
import java.util.Locale;

public class MainActivity extends Activity {
    private static final int BG=0xFFF2FAFD, CARD=Color.WHITE, TEXT=0xFF142B3A, MUTED=0xFF718995;
    private static final int CYAN=0xFF21C6D2, BLUE=0xFF329CE8, PALE=0xFFE4F8FA, LINE=0xFFDCEEF2;
    private LinearLayout shell, content, nav;
    private EditText hostInput,userInput,passInput;
    private TextView connectionStatus;
    private String address="http://192.168.100.1";
    private volatile String lastRouterHtml="";
    private int currentTab=0;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        address=load("host"); if(address.isEmpty()) address="http://192.168.100.1";
        Window w=getWindow(); w.setStatusBarColor(BG); w.setNavigationBarColor(BG);
        w.getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);
        buildShell(); showTab(0);
    }
    private int dp(float v){return (int)(v*getResources().getDisplayMetrics().density+0.5f);}
    private GradientDrawable shape(int color,int radius){
        GradientDrawable d=new GradientDrawable();d.setColor(color);d.setCornerRadius(dp(radius));return d;
    }
    private GradientDrawable gradient(int a,int b,int radius){
        GradientDrawable d=new GradientDrawable(GradientDrawable.Orientation.TL_BR,new int[]{a,b});d.setCornerRadius(dp(radius));return d;
    }
    private TextView text(String s,int size,int color,boolean bold){
        TextView t=new TextView(this);t.setText(s);t.setTextSize(size);t.setTextColor(color);
        t.setIncludeFontPadding(false);if(bold)t.setTypeface(Typeface.DEFAULT,Typeface.BOLD);return t;
    }
    private LinearLayout col(){LinearLayout l=new LinearLayout(this);l.setOrientation(1);return l;}
    private LinearLayout row(){LinearLayout l=new LinearLayout(this);l.setOrientation(0);l.setGravity(Gravity.CENTER_VERTICAL);return l;}
    private LinearLayout.LayoutParams lp(int w,int h){return new LinearLayout.LayoutParams(w<0?w:dp(w),h<0?h:dp(h));}
    private void gap(LinearLayout p,int h){View v=new View(this);p.addView(v,lp(1,h));}
    private void buildShell(){
        shell=col();shell.setBackgroundColor(BG);
        shell.setOnApplyWindowInsetsListener((v,insets)->{
            int top=0,bottom=0;
            if(android.os.Build.VERSION.SDK_INT>=30){android.graphics.Insets i=insets.getInsets(WindowInsets.Type.systemBars());top=i.top;bottom=i.bottom;}
            else{top=insets.getSystemWindowInsetTop();bottom=insets.getSystemWindowInsetBottom();}
            shell.setPadding(0,top,0,bottom);return insets;
        });
        FrameLayoutHost();
    }
    private void FrameLayoutHost(){
        android.widget.FrameLayout frame=new android.widget.FrameLayout(this);
        content=col();content.setPadding(dp(20),dp(18),dp(20),dp(18));
        ScrollView scroll=new ScrollView(this);scroll.setFillViewport(true);scroll.setClipToPadding(false);scroll.addView(content);
        frame.addView(scroll,new android.widget.FrameLayout.LayoutParams(-1,-1));
        shell.addView(frame,new LinearLayout.LayoutParams(-1,0,1));
        nav=row();nav.setBackgroundColor(Color.WHITE);nav.setElevation(dp(12));nav.setPadding(dp(5),dp(8),dp(5),dp(7));
        shell.addView(nav,lp(-1,66));setContentView(shell);shell.requestApplyInsets();
    }
    private void animateIn(View v){
        v.setAlpha(0f);v.setTranslationY(dp(14));
        v.animate().alpha(1f).translationY(0).setDuration(360).setInterpolator(new DecelerateInterpolator()).start();
    }
    private LinearLayout card(){
        LinearLayout c=col();c.setPadding(dp(17),dp(17),dp(17),dp(17));c.setBackground(shape(CARD,23));
        c.setElevation(dp(2));LinearLayout.LayoutParams p=lp(-1,-2);p.bottomMargin=dp(13);c.setLayoutParams(p);return c;
    }
    private void heading(String eyebrow,String title,String subtitle){
        TextView e=text(eyebrow.toUpperCase(),10,CYAN,true);e.setLetterSpacing(.15f);content.addView(e);gap(content,8);
        content.addView(text(title,29,TEXT,true));gap(content,6);
        TextView s=text(subtitle,13,MUTED,false);s.setLineSpacing(dp(3),1f);content.addView(s);gap(content,21);
    }
    private void section(LinearLayout p,String title,String end){
        LinearLayout r=row();r.addView(text(title,17,TEXT,true));
        if(end!=null){View sp=new View(this);r.addView(sp,new LinearLayout.LayoutParams(0,1,1));r.addView(text(end,11,CYAN,true));}
        p.addView(r);
    }
    private void pill(LinearLayout p,String value,int color){
        TextView t=text("●  "+value,10,color,true);t.setPadding(dp(10),dp(7),dp(10),dp(7));
        t.setBackground(shape(0xFFEAF7F8,30));p.addView(t);
    }
    private void action(LinearLayout p,String title,String subtitle,String symbol,View.OnClickListener click){
        LinearLayout r=row();r.setPadding(dp(12),dp(12),dp(10),dp(12));r.setBackground(shape(0xFFF4FAFC,16));
        TextView icon=text(symbol,19,CYAN,true);icon.setGravity(Gravity.CENTER);icon.setBackground(shape(PALE,13));r.addView(icon,lp(42,42));
        LinearLayout words=col();words.setPadding(dp(11),0,0,0);words.addView(text(title,14,TEXT,true));gap(words,4);words.addView(text(subtitle,11,MUTED,false));
        r.addView(words,new LinearLayout.LayoutParams(0,-2,1));r.addView(text("›",27,0xFF9AB2BC,false));
        r.setClickable(true);r.setFocusable(true);r.setOnClickListener(click);
        LinearLayout.LayoutParams pms=lp(-1,-2);pms.bottomMargin=dp(8);p.addView(r,pms);
    }
    private void showTab(int tab){
        currentTab=tab;content.removeAllViews();nav.removeAllViews();
        if(tab==0)dashboard();else if(tab==1)security();else if(tab==2)parental();else more();
        String[] names={"Hálózat","Biztonság","Szülői felügyelet","Egyéb"};
        String[] icons={"⌂","◇","◉","•••"};
        for(int i=0;i<4;i++){
            final int n=i;LinearLayout item=col();item.setGravity(Gravity.CENTER);
            TextView ic=text(icons[i],21,i==tab?CYAN:0xFF9BAEB7,true);ic.setGravity(Gravity.CENTER);item.addView(ic);
            gap(item,4);TextView tx=text(names[i],9,i==tab?CYAN:0xFF9BAEB7,i==tab);tx.setGravity(Gravity.CENTER);item.addView(tx);
            item.setOnClickListener(v->showTab(n));nav.addView(item,new LinearLayout.LayoutParams(0,-1,1));
        }
        animateIn(content);
    }
    private void dashboard(){
        heading("HUAWEI  /  HG8147X6","Hálózat","Minden fontos hálózati információ egy helyen.");
        LinearLayout hero=card();hero.setBackground(gradient(0xFF20C4D0,0xFF319CE8,25));
        LinearLayout top=row();top.addView(text("OTTHONI ROUTER",10,0xFFE9FFFF,true));
        View sp=new View(this);top.addView(sp,new LinearLayout.LayoutParams(0,1,1));pill(top,"ELLENŐRIZENDŐ",0xFFB36A00);hero.addView(top);
        gap(hero,20);hero.addView(text("Üdv itthon!",27,Color.WHITE,true));gap(hero,7);
        TextView sub=text("A router helyi kezelőfelületének állapotát ellenőrizheted innen.",13,0xFFE8FFFF,false);sub.setLineSpacing(dp(3),1f);hero.addView(sub);
        gap(hero,18);
        LinearLayout orb=row();orb.setGravity(Gravity.CENTER);
        TextView router=text("⌂",42,Color.WHITE,true);router.setGravity(Gravity.CENTER);router.setBackground(shape(0x55FFFFFF,70));orb.addView(router,lp(76,76));
        hero.addView(orb);gap(hero,15);
        TextView btn=text("Kapcsolat ellenőrzése  →",14,0xFF147D9B,true);btn.setGravity(Gravity.CENTER);btn.setPadding(0,dp(13),0,dp(13));btn.setBackground(shape(Color.WHITE,15));
        btn.setOnClickListener(v->checkRouter());hero.addView(btn);
        connectionStatus=text("A kapcsolatot még nem ellenőriztük.",11,0xFFE8FFFF,false);connectionStatus.setGravity(Gravity.CENTER);connectionStatus.setTextIsSelectable(true);connectionStatus.setLineSpacing(dp(3),1f);connectionStatus.setOnLongClickListener(v->{copyRouterHtml();return true;});gap(hero,10);hero.addView(connectionStatus);
        content.addView(hero);section(content,"Gyors áttekintés","");gap(content,10);
        LinearLayout metrics=row();metrics.addView(metric("↓","Letöltés","— Mbps"),new LinearLayout.LayoutParams(0,-2,1));
        View spacer=new View(this);metrics.addView(spacer,lp(10,1));metrics.addView(metric("↑","Feltöltés","— Mbps"),new LinearLayout.LayoutParams(0,-2,1));content.addView(metrics);
        LinearLayout net=card();section(net,"Hálózati térkép","");gap(net,15);topology(net);gap(net,10);
        TextView note=text("A kapcsolatok szemléltetése. A router és a kliensek tényleges állapota még nincs lekérdezve.",11,MUTED,false);net.addView(note);content.addView(net);
        LinearLayout clients=card();section(clients,"Csatlakoztatott eszközök","NINCS ADAT");gap(clients,12);
        clients.addView(text("Az eszközlista még nem érhető el.",14,TEXT,true));gap(clients,5);
        clients.addView(text("A HG8147X6 firmware API-jának feltérképezése szükséges a valós kliensadatokhoz.",12,MUTED,false));content.addView(clients);
        LinearLayout.LayoutParams last=lp(-1,-2);content.addView(text("Huawei Router Manager  ·  Preview 0.3.0",10,MUTED,false));
    }
    private LinearLayout metric(String icon,String name,String value){
        LinearLayout c=card();c.setPadding(dp(14),dp(15),dp(14),dp(15));c.addView(text(icon,20,CYAN,true));gap(c,10);
        c.addView(text(name.toUpperCase(),10,MUTED,true));gap(c,5);c.addView(text(value,20,TEXT,true));return c;
    }
    private void topology(LinearLayout parent){
        LinearLayout line=row();line.setGravity(Gravity.CENTER);line.addView(node("⌂","INTERNET"));
        TextView link=text(" ─── ",15,CYAN,true);line.addView(link);
        TextView router=text("◉",30,BLUE,true);router.setGravity(Gravity.CENTER);router.setBackground(shape(0xFFE2F7FA,60));line.addView(router,lp(58,58));
        TextView link2=text(" ─── ",15,CYAN,true);line.addView(link2);line.addView(node("▣","ESZKÖZÖK"));
        parent.addView(line);
        View pulse=new View(this);pulse.setBackground(shape(CYAN,8));LinearLayout.LayoutParams p=lp(8,8);p.gravity=Gravity.CENTER;p.topMargin=dp(7);parent.addView(pulse,p);
        ObjectAnimator a=ObjectAnimator.ofFloat(pulse,"alpha",1f,.25f,1f);a.setDuration(1500);a.setRepeatCount(ValueAnimator.INFINITE);a.start();
    }
    private LinearLayout node(String icon,String name){
        LinearLayout n=col();n.setGravity(Gravity.CENTER);TextView i=text(icon,20,CYAN,true);i.setGravity(Gravity.CENTER);i.setBackground(shape(PALE,50));n.addView(i,lp(46,46));gap(n,5);n.addView(text(name,9,MUTED,true));
        // The small topology nodes are illustrative, not discovered network devices.
        return n;
    }
    private void security(){
        heading("VÉDELEM  /  BIZTONSÁG","Biztonság","A hálózat védelmi állapotának áttekintése.");
        LinearLayout hero=card();hero.setBackground(gradient(0xFF159FC7,0xFF21C9C9,24));
        TextView shield=text("✓",48,Color.WHITE,true);shield.setGravity(Gravity.CENTER);hero.addView(shield,lp(-1,82));
        TextView title=text("A biztonsági ellenőrzés még nincs bekapcsolva",18,Color.WHITE,true);title.setGravity(Gravity.CENTER);hero.addView(title);
        gap(hero,8);TextView sub=text("A router védelmi funkcióit és naplóit még nem olvassuk ki.",12,0xFFE9FFFF,false);sub.setGravity(Gravity.CENTER);hero.addView(sub);content.addView(hero);
        LinearLayout c=card();section(c,"Biztonsági eszközök","");gap(c,12);
        action(c,"Router tűzfal","Állapot lekérdezése később","◈",v->info("Ehhez a router firmware API-ját kell azonosítani."));
        action(c,"Csatlakozási napló","Gyanús aktivitás ellenőrzése","⌕",v->info("A naplóolvasás még nincs implementálva."));
        action(c,"Wi-Fi védelem","Titkosítás és hálózati beállítások","⌁",v->info("A Wi-Fi konfiguráció olvasása még nincs implementálva."));
        content.addView(c);
    }
    private void parental(){
        heading("CSALÁD  /  FELÜGYELET","Szülői felügyelet","Eszköz- és hozzáférés-kezelés egy helyen.");
        LinearLayout c=card();TextView icon=text("◉",42,CYAN,true);icon.setGravity(Gravity.CENTER);c.addView(icon);gap(c,10);
        TextView title=text("A funkció még nem támogatott",19,TEXT,true);title.setGravity(Gravity.CENTER);c.addView(title);gap(c,8);
        TextView sub=text("A készülékek azonosítása, időkorlátok és internet-hozzáférés tiltása csak a router által biztosított API-val működhet. Jelenleg nem küldünk módosító parancsokat.",12,MUTED,false);sub.setGravity(Gravity.CENTER);sub.setLineSpacing(dp(3),1f);c.addView(sub);content.addView(c);
        LinearLayout c2=card();section(c2,"Később elérhető funkciók","TERVEZETT");gap(c2,12);
        action(c2,"Eszközprofilok","Saját név és eszközcsoportok","▤",v->info("A funkció fejlesztés alatt áll."));
        action(c2,"Időkorlátok","Internethasználati ütemezés","◷",v->info("A funkció fejlesztés alatt áll."));
        action(c2,"Hozzáférés szüneteltetése","Kliens ideiglenes tiltása","⊘",v->info("A funkció fejlesztés alatt áll."));content.addView(c2);
    }
    private void more(){
        heading("BEÁLLÍTÁSOK  /  TOVÁBBI","Egyéb","Kapcsolat, alkalmazás és diagnosztika.");
        LinearLayout c=card();section(c,"Router kezelése","");gap(c,12);
        action(c,"Kapcsolat beállítása","Helyi cím és hitelesítő adatok","⌘",v->settings());
        action(c,"Kapcsolat tesztelése","HTTP elérhetőség ellenőrzése","↗",v->checkRouter());
        action(c,"HTTPS kezelőfelület vizsgálata","Biztonságos routeroldal betöltése a 80-as porton","🔒",v->checkRouterHttps());
        action(c,"Diagnosztika","Működési információk","⌕",v->info("A részletes diagnosztika későbbi verzióban érkezik."));
        connectionStatus=text("A router diagnosztikai eredményei itt jelennek meg.",11,MUTED,false);connectionStatus.setTextIsSelectable(true);connectionStatus.setOnLongClickListener(v->{copyRouterHtml();return true;});c.addView(connectionStatus);content.addView(c);
        LinearLayout about=card();section(about,"Az alkalmazásról","");gap(about,9);
        about.addView(text("Huawei Router Manager",16,TEXT,true));gap(about,5);
        about.addView(text("0.3.4 Preview  ·  HG8147X6 előkészítő kliens",12,MUTED,false));gap(about,10);
        about.addView(text("A kliens már képes a router HTTPS-kezelőfelületének biztonságos, tanúsítvány-ujjlenyomathoz kötött vizsgálatára. Bejelentkezés, forgalommérés és eszköztiltás még nincs implementálva.",11,MUTED,false));content.addView(about);
    }
    private void settings(){
        content.removeAllViews();heading("KAPCSOLAT  /  ROUTER","Router beállítása","A helyi kezelőfelület adatai ezen a telefonon tárolódnak.");
        LinearLayout c=card();hostInput=field("http://192.168.100.1",address,false);
        userInput=field("Felhasználónév",load("username"),false);passInput=field("Jelszó",decrypt(load("secret")),true);
        fieldBlock(c,"ROUTER CÍME",hostInput);fieldBlock(c,"FELHASZNÁLÓNÉV",userInput);fieldBlock(c,"JELSZÓ",passInput);
        c.addView(text("A jelszó Android Keystore által védett AES/GCM titkosítással kerül helyi tárolásra. Nem kerül a GitHubra.",11,MUTED,false));gap(c,15);
        action(c,"Mentés","Helyi titkosított tárolás","✓",v->{
            address=hostInput.getText().toString().trim();if(address.isEmpty()){info("Add meg a router címét.");return;}
            save("host",address);save("username",userInput.getText().toString());save("secret",encrypt(passInput.getText().toString()));connectionStatus.setText("Beállítások mentve ezen a telefonon.");});
        connectionStatus=text("A teszt csak HTTP GET kérést küld, nem jelentkezik be.",11,MUTED,false);connectionStatus.setTextIsSelectable(true);connectionStatus.setLineSpacing(dp(3),1f);connectionStatus.setOnLongClickListener(v->{copyRouterHtml();return true;});c.addView(connectionStatus);
        content.addView(c);action(content,"Vissza","Főoldal","←",v->showTab(3));
    }
    private EditText field(String hint,String value,boolean password){
        EditText e=new EditText(this);e.setSingleLine(true);e.setText(value);e.setHint(hint);e.setTextColor(TEXT);e.setHintTextColor(MUTED);e.setTextSize(14);
        e.setPadding(dp(13),dp(11),dp(13),dp(11));e.setBackground(shape(0xFFF1F8FA,13));if(password)e.setInputType(129);return e;
    }
    private void fieldBlock(LinearLayout p,String title,EditText e){p.addView(text(title,10,MUTED,true));gap(p,6);p.addView(e);gap(p,14);}
    private void checkRouter(){
        final String target=hostInput!=null&&currentTab==3?hostInput.getText().toString().trim():address;
        if(target.isEmpty()){if(connectionStatus!=null)connectionStatus.setText("Add meg a router címét a beállításokban.");else Toast.makeText(this,"Add meg a router címét a beállításokban.",Toast.LENGTH_LONG).show();return;}
        if(connectionStatus!=null)connectionStatus.setText("Router webfelületének vizsgálata…");
        new Thread(()->{
            String result; HttpURLConnection con=null;
            try{
                URL base=new URL(target.endsWith("/")?target:target+"/");
                con=(HttpURLConnection)base.openConnection();con.setConnectTimeout(6000);con.setReadTimeout(6000);
                con.setRequestMethod("GET");con.setInstanceFollowRedirects(true);
                con.setRequestProperty("User-Agent","HuaweiRouterManager/0.3.3 (local diagnostics)");
                int code=con.getResponseCode();
                InputStream in=(code>=400)?con.getErrorStream():con.getInputStream();
                ByteArrayOutputStream out=new ByteArrayOutputStream();
                if(in!=null){byte[] buf=new byte[4096];int n,total=0;while((n=in.read(buf))>0&&total<262144){out.write(buf,0,n);total+=n;}in.close();}
                String html=new String(out.toByteArray(),StandardCharsets.UTF_8);
                lastRouterHtml=html;
                String title=match(html,"(?is)<title[^>]*>(.*?)</title>");
                String form=match(html,"(?is)<form[^>]*action\\s*=\\s*['\\\"]?([^'\\\"\\s>]+)");
                String scripts=joinMatches(html,"(?is)<script[^>]*src\\s*=\\s*['\\\"]([^'\\\"]+)");
                String inputs=joinMatches(html,"(?is)<input[^>]*(?:name|id)\\s*=\\s*['\\\"]([^'\\\"]+)");
                StringBuilder b=new StringBuilder();
                b.append("HTTP válasz: ").append(code).append("\n");
                b.append("Végső URL: ").append(con.getURL()).append("\n");
                b.append("Content-Type: ").append(con.getContentType()).append("\n");
                b.append("Oldalcím: ").append(title.isEmpty()?"(nincs)":title).append("\n");
                b.append("Űrlap action: ").append(form.isEmpty()?"(nem található)":form).append("\n");
                b.append("Input mezők neve/ID-je: ").append(inputs.isEmpty()?"(nem található)":inputs).append("\n");
                b.append("Külső JavaScript fájlok: ").append(scripts.isEmpty()?"(nincs)":scripts).append("\n");
                b.append("\nHTML mérete: ").append(html.length()).append(" karakter");
                b.append("\nIframe-ek száma: ").append(countMatches(html,"(?is)<iframe\\b"));
                b.append("\nInline JavaScript blokkok: ").append(countMatches(html,"(?is)<script(?![^>]*src)[^>]*>"));
                b.append("\nA HTML-forrás másolásához tartsd hosszan nyomva ezt az eredményt.");
                result=b.toString();
            }catch(Exception e){result="A vizsgálat nem sikerült: "+e.getClass().getSimpleName()+" – "+e.getMessage();}
            finally{if(con!=null)con.disconnect();}
            final String msg=result;runOnUiThread(()->{if(connectionStatus!=null)connectionStatus.setText(msg);else Toast.makeText(this,msg,Toast.LENGTH_LONG).show();});
        }).start();
    }
    private void checkRouterHttps(){
        final String target=hostInput!=null&&currentTab==3?hostInput.getText().toString().trim():address;
        if(target.isEmpty()){info("Előbb állítsd be a router címét.");return;}
        if(connectionStatus!=null)connectionStatus.setText("HTTPS kapcsolat vizsgálata a router 80-as portján…");
        new Thread(()->{
            HttpsURLConnection con=null; String report=null, fingerprint=null, host=null;
            try{
                URL configured=new URL(target);
                host=configured.getHost();
                final String routerHostname=host;
                URL secure=new URL("https",routerHostname,80,"/");
                String pinKey="tls_pin_"+host.replaceAll("[^A-Za-z0-9]","_");
                String savedPin=load(pinKey);
                final String expected=savedPin;
                final String[] observed={null};
                TrustManager[] managers=new TrustManager[]{new X509TrustManager(){
                    public void checkClientTrusted(X509Certificate[] chain,String authType){}
                    public void checkServerTrusted(X509Certificate[] chain,String authType) throws java.security.cert.CertificateException {
                        if(chain==null||chain.length==0)throw new java.security.cert.CertificateException("A router nem küldött tanúsítványt.");
                        try{
                            String fp=sha256(chain[0]);observed[0]=fp;
                            if(expected!=null&&!expected.isEmpty()&&!expected.equals(fp))
                                throw new java.security.cert.CertificateException("A router HTTPS-tanúsítványa megváltozott. Biztonsági okból megszakítva.");
                        }catch(java.security.cert.CertificateException e){throw e;}
                        catch(Exception e){throw new java.security.cert.CertificateException(e);}
                    }
                    public X509Certificate[] getAcceptedIssuers(){return new X509Certificate[0];}
                }};
                SSLContext ssl=SSLContext.getInstance("TLS");ssl.init(null,managers,new java.security.SecureRandom());
                con=(HttpsURLConnection)secure.openConnection();con.setSSLSocketFactory(ssl.getSocketFactory());
                con.setHostnameVerifier((session,requestedHost)->routerHostname.equalsIgnoreCase(requestedHost));
                con.setConnectTimeout(8000);con.setReadTimeout(8000);con.setRequestMethod("GET");
                con.setRequestProperty("User-Agent","HuaweiRouterManager/0.3.4");
                int code=con.getResponseCode();
                InputStream in=(code>=400)?con.getErrorStream():con.getInputStream();
                ByteArrayOutputStream out=new ByteArrayOutputStream();
                if(in!=null){byte[] buf=new byte[4096];int n,total=0;while((n=in.read(buf))>0&&total<524288){out.write(buf,0,n);total+=n;}in.close();}
                String html=new String(out.toByteArray(),StandardCharsets.UTF_8);
                lastRouterHtml=html;fingerprint=observed[0];
                String title=match(html,"(?is)<title[^>]*>(.*?)</title>");
                String form=match(html,"(?is)<form[^>]*action\\s*=\\s*['\\\"]?([^'\\\"\\s>]+)");
                String inputs=joinMatches(html,"(?is)<input[^>]*(?:name|id)\\s*=\\s*['\\\"]([^'\\\"]+)");
                String scripts=joinMatches(html,"(?is)<script[^>]*src\\s*=\\s*['\\\"]([^'\\\"]+)");
                report="HTTPS válasz: "+code+"\nCím: "+secure+"\nOldalcím: "+(title.isEmpty()?"(nincs)":title)
                    +"\nŰrlap action: "+(form.isEmpty()?"(nem található)":form)
                    +"\nInput mezők: "+(inputs.isEmpty()?"(nincs)":inputs)
                    +"\nJavaScript fájlok: "+(scripts.isEmpty()?"(nincs)":scripts)
                    +"\nHTML méret: "+html.length()+" karakter\nTanúsítvány SHA-256: "+fingerprint;
                if(expected!=null&&!expected.isEmpty()) report="Rögzített tanúsítvány ellenőrizve.\n"+report;
            }catch(Exception e){report="HTTPS vizsgálat sikertelen: "+e.getClass().getSimpleName()+" – "+e.getMessage();}
            finally{if(con!=null)con.disconnect();}
            final String result=report, fp=fingerprint, routerHost=host;
            runOnUiThread(()->{
                if(fp!=null){
                    String key="tls_pin_"+routerHost.replaceAll("[^A-Za-z0-9]","_");
                    String existing=load(key);
                    if(existing.isEmpty()){
                        new android.app.AlertDialog.Builder(this)
                            .setTitle("Router HTTPS-tanúsítvány")
                            .setMessage("Első kapcsolat ehhez a routerhez. A tanúsítvány SHA-256 ujjlenyomata:\n\n"+fp+"\n\nCsak akkor fogadd el, ha biztosan a saját routered helyi kezelőfelületéhez csatlakozol. Az elfogadás után az alkalmazás ehhez az ujjlenyomathoz köti a HTTPS-kapcsolatot.")
                            .setNegativeButton("Mégse",(d,w)->{if(connectionStatus!=null)connectionStatus.setText("A tanúsítvány nincs elfogadva; HTTPS-adat nem kerül felhasználásra.");})
                            .setPositiveButton("Elfogadom",(d,w)->{save(key,fp);if(connectionStatus!=null)connectionStatus.setText(result);})
                            .show();
                    }else if(connectionStatus!=null)connectionStatus.setText(result);
                }else if(connectionStatus!=null)connectionStatus.setText(result);
                else info(result);
            });
        }).start();
    }
    private String sha256(X509Certificate cert) throws Exception{
        byte[] digest=MessageDigest.getInstance("SHA-256").digest(cert.getEncoded());
        StringBuilder b=new StringBuilder();for(byte v:digest)b.append(String.format(Locale.US,"%02X",v&0xff));
        return b.toString().replaceAll("(.{2})","$1:").replaceAll(":$","");
    }
    private String match(String source,String regex){
        Matcher m=Pattern.compile(regex).matcher(source);return m.find()?m.group(1).replaceAll("\\s+"," ").trim():"";
    }
    private int countMatches(String source,String regex){Matcher m=Pattern.compile(regex).matcher(source);int n=0;while(m.find())n++;return n;}
    private void copyRouterHtml(){
        if(lastRouterHtml.isEmpty()){info("Előbb futtasd a kapcsolatvizsgálatot.");return;}
        android.content.ClipboardManager cm=(android.content.ClipboardManager)getSystemService(CLIPBOARD_SERVICE);
        cm.setPrimaryClip(android.content.ClipData.newPlainText("Router HTML",lastRouterHtml));
        Toast.makeText(this,"A HTML-forrás a vágólapra került. Megosztás előtt ellenőrizd a személyes és eszközazonosító adatokat.",Toast.LENGTH_LONG).show();
    }
    private String joinMatches(String source,String regex){
        Matcher m=Pattern.compile(regex).matcher(source);StringBuilder b=new StringBuilder();int count=0;
        while(m.find()&&count<12){if(count++>0)b.append(", ");b.append(m.group(1));}
        return b.toString();
    }
    private void info(String s){new android.app.AlertDialog.Builder(this).setMessage(s).setPositiveButton("Rendben",null).show();}
    private SharedPreferences prefs(){return getSharedPreferences("router",MODE_PRIVATE);}
    private String load(String k){return prefs().getString(k,"");}
    private void save(String k,String v){prefs().edit().putString(k,v).apply();}
    private SecretKey key() throws Exception{
        KeyStore ks=KeyStore.getInstance("AndroidKeyStore");ks.load(null);if(ks.containsAlias("router_key"))return (SecretKey)ks.getKey("router_key",null);
        KeyGenerator kg=KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES,"AndroidKeyStore");
        kg.init(new KeyGenParameterSpec.Builder("router_key",KeyProperties.PURPOSE_ENCRYPT|KeyProperties.PURPOSE_DECRYPT)
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM).setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build());return kg.generateKey();
    }
    private String encrypt(String s){
        if(s.isEmpty())return "";try{Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.ENCRYPT_MODE,key());byte[] enc=c.doFinal(s.getBytes(StandardCharsets.UTF_8));
            byte[] iv=c.getIV(),all=new byte[iv.length+enc.length];System.arraycopy(iv,0,all,0,iv.length);System.arraycopy(enc,0,all,iv.length,enc.length);return Base64.encodeToString(all,Base64.NO_WRAP);
        }catch(Exception e){return "";}
    }
    private String decrypt(String s){
        if(s.isEmpty())return "";try{byte[] all=Base64.decode(s,Base64.NO_WRAP),iv=new byte[12],enc=new byte[all.length-12];System.arraycopy(all,0,iv,0,12);System.arraycopy(all,12,enc,0,enc.length);
            Cipher c=Cipher.getInstance("AES/GCM/NoPadding");c.init(Cipher.DECRYPT_MODE,key(),new GCMParameterSpec(128,iv));return new String(c.doFinal(enc),StandardCharsets.UTF_8);
        }catch(Exception e){return "";}
    }
}