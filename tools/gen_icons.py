"""Zeichnet die Menü-Icons (32×32) für die Hauptpunkte und Unterseiten.

Aufruf: python3 tools/gen_icons.py src/main/resources/assets/citybuildmenu/textures/gui/icons
Legt zusätzlich eine Vorschau (preview.png) im Ordner darüber an. Braucht Pillow und DejaVu-Schriften."""
import sys
from PIL import Image, ImageDraw, ImageFont, ImageFilter
F = '/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf'
FR = '/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf'
SPEC = [
 # id, name, color, glyph
 ("start","Start","#2FA39A","★"),("start_steps","Erste Schritte","#2FA39A","⚑"),("start_news","Neuigkeiten","#2FA39A","✶"),
 ("travel","Reisen","#3B7DD8","✈"),("travel_places","Orte & Welten","#3B7DD8","♁"),("travel_homes","Zuhause","#3B7DD8","⌂"),("travel_tp","Teleport & Besuch","#3B7DD8","⇄"),
 ("plot","Grundstück","#4E9F3D","▦"),("plot_mine","Mein Grundstück","#4E9F3D","⚐"),("plot_costs","Kosten & Kasse","#4E9F3D","⚖"),("plot_market","Markt & Baupläne","#4E9F3D","✎"),("plot_team","Team & Vermieten","#4E9F3D","☗"),
 ("money","Geld & Beruf","#C08A22","⛃"),("money_account","Konto","#C08A22","◈"),("money_job","Beruf","#C08A22","⚒"),("money_city","Stadtkasse","#C08A22","♜"),
 ("trade","Handel","#D46F28","❖"),("trade_shop","Einkaufen","#D46F28","♦"),("trade_auction","Auktionshaus","#D46F28","☛"),("trade_myshop","Mein Laden","#D46F28","☖"),("trade_lot","Ladenlokal","#D46F28","▣"),("trade_jobs","Aufträge & Brett","#D46F28","✔"),("trade_company","Firma","#D46F28","♚"),
 ("community","Gemeinschaft","#D24D67","♥"),("community_friends","Freunde","#D24D67","☺"),("community_mail","Post & Chat","#D24D67","✉"),("community_online","Spieler online","#D24D67","☻"),("community_police","Polizei & Recht","#D24D67","⚠"),
 ("events","Events","#9356C9","✸"),("events_tasks","Aufgaben & Kalender","#9356C9","☑"),("events_fests","Events & Feste","#9356C9","✿"),("events_luck","Glück & Belohnungen","#9356C9","♣"),("events_arena","Arena","#9356C9","⚔"),("events_vote","Wahl & Wettbewerb","#9356C9","♔"),
 ("profile","Mein Profil","#5466DB","♟"),("profile_me","Profil & Erfolge","#5466DB","✮"),("profile_rank","Aufstieg & Ranglisten","#5466DB","⬆"),
 ("donate","Spenden","#D9A520","❤"),("donate_support","Unterstützen","#D9A520","♡"),("donate_cosmetics","Kosmetik & Extras","#D9A520","❀"),
 ("help","Hilfe","#3E98BF","?"),("help_faq","Fragen & Support","#3E98BF","☎"),("help_commands","Befehle","#3E98BF","⌘"),("help_rules","Regeln","#3E98BF","☰"),
 ("settings","Einstellungen","#6F7C84","⚙"),("settings_look","Aussehen","#6F7C84","◐"),("settings_display","Anzeige & Hinweise","#6F7C84","▤"),
 ("team","Team","#2B8A5A","✜"),("team_players","Spieler","#2B8A5A","☻"),("team_tools","Werkzeuge","#2B8A5A","⚒"),
 ("admin","Admin","#B83A2E","♛"),("admin_city","Stadt","#B83A2E","⬢"),("admin_server","Server","#B83A2E","☷"),
]
def hexrgb(h): return tuple(int(h[i:i+2],16) for i in (1,3,5))
def mix(a,b,t): return tuple(int(a[i]+(b[i]-a[i])*t) for i in range(3))
S=4; N=32; R=N*S
def icon(color, glyph, main):
    c=hexrgb(color)
    img=Image.new('RGBA',(R,R),(0,0,0,0))
    top=mix(c,(255,255,255),0.22); bot=mix(c,(0,0,0),0.28)
    grad=Image.new('RGBA',(R,R))
    gd=ImageDraw.Draw(grad)
    for y in range(R):
        gd.line([(0,y),(R,y)],fill=mix(top,bot,y/R)+(255,))
    mask=Image.new('L',(R,R),0); md=ImageDraw.Draw(mask)
    m=1*S
    md.rounded_rectangle([m,m,R-m-1,R-m-1],radius=7*S,fill=255)
    img.paste(grad,(0,0),mask)
    d=ImageDraw.Draw(img)
    brass=(214,170,84) if main else (190,160,110)
    d.rounded_rectangle([m,m,R-m-1,R-m-1],radius=7*S,outline=brass+(255,),width=int(1.6*S))
    d.rounded_rectangle([m+2*S,m+2*S,R-m-1-2*S,R-m-1-2*S],radius=5*S,outline=(255,255,255,45),width=S//2+1)
    # glyph
    size=int((19 if main else 17)*S)
    font=ImageFont.truetype(F if glyph in "?" else FR,size)
    bb=d.textbbox((0,0),glyph,font=font)
    gw,gh=bb[2]-bb[0],bb[3]-bb[1]
    scale=min(1.0,(20*S)/max(gw,gh))
    if scale<1:
        font=ImageFont.truetype(FR,int(size*scale)); bb=d.textbbox((0,0),glyph,font=font); gw,gh=bb[2]-bb[0],bb[3]-bb[1]
    x=(R-gw)/2-bb[0]; y=(R-gh)/2-bb[1]
    sh=Image.new('RGBA',(R,R),(0,0,0,0)); sd=ImageDraw.Draw(sh)
    sd.text((x+S*1.2,y+S*1.4),glyph,font=font,fill=(30,20,10,150))
    sh=sh.filter(ImageFilter.GaussianBlur(S*0.6))
    img=Image.alpha_composite(img,sh)
    d=ImageDraw.Draw(img)
    d.text((x,y),glyph,font=font,fill=(255,247,228,255),stroke_width=0)
    return img.resize((N,N),Image.LANCZOS)
out=sys.argv[1]
for id_,name,color,g in SPEC:
    icon(color,g,'_' not in id_).save(f"{out}/{id_}.png")
# preview sheet
cols=8; cell=150
rows=(len(SPEC)+cols-1)//cols
sheet=Image.new('RGB',(cols*cell,rows*cell),(27,32,45))
sd=ImageDraw.Draw(sheet); lf=ImageFont.truetype(FR,13)
for i,(id_,name,color,g) in enumerate(SPEC):
    im=Image.open(f"{out}/{id_}.png").resize((96,96),Image.NEAREST)
    cx=(i%cols)*cell; cy=(i//cols)*cell
    sheet.paste(im,(cx+27,cy+10),im)
    tw=sd.textlength(name,font=lf)
    sd.text((cx+(cell-tw)/2,cy+115),name,font=lf,fill=(230,230,230))
sheet.save(f"{out}/../preview.png")
