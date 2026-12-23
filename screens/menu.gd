extends "res://screens/story.gd"
var probe: Node

func panel() -> void:
	if pane=="single":
		photo(album,true)
		return
	box(-20,-80,400,960,Color(NIGHT,.61))
	var y := maxf(top+58,bottom-584)
	plaque(9,y,342,bottom-y+20,NIGHT,GOLD,1.4,16)
	plaque(14,y+5,332,bottom-y+24,Color.TRANSPARENT,Color(GOLD,.3),1,12)
	var title:String = {"reset":"restart","album":"photos","visitors":"visitor","away":"away"}.get(pane,pane)
	label(t(title),180,y+41,23,GOLD,235)
	if pane!="away":
		hit("close",289,y+12,54,58,t("close_menu"))
		for j in [-1,1]: stroke(307,y+41-j*8,323,y+41+j*8,PAPER,2.8)
		match pane:
			"menu":
				actor(1,180,y+193,1,1,.73)
				label(t("card")%[s.age,s.cash],180,y+217)
				for i in range(3):
					var key:String = ["photos","memories","settings"][i]
					button("album" if i==0 else key,t(key),180,y+268+61*i,279,1)
				if s.stall and not life.shop:
					label(t("demo"),180,y+440,14,PAPER,302)
					label(t("best_run")%s.star_best if s.rounds>0 else t("best")%s.best,180,y+472,14,MINT)
				button("home",t("home"),180,bottom-56,277)
			"settings":
				for i in range(6):
					var key:String = ["sound","buzz","calm","taps","gentle","large"][i]
					var a := y+95+i*52
					var txt := t("gentle_stories" if key=="gentle" else key)
					var val := "%d%%"%roundi(s.large*100) if key=="large" else t("on" if s[key] else "off")
					label(txt,119,a,16,PAPER,190)
					plaque(222,a-20,99,40,PINE if s[key] else INK,GOLD)
					label(val,271,a,15,PAPER,86)
					hit("set_"+key,23,a-25,306,50,txt+" "+val)
				button("credits",t("credits"),180,y+422,277,1)
				button("reset",t("restart"),180,y+487,277,2)
				small("close",t("back"),180,bottom-35)
			"credits":
				label(t("maker"),180,y+105,14,PAPER,300)
				var lines := t("license").split("\n")
				for i in range(lines.size()):label(lines[i],180,y+154+i*41,15,MINT,301)
				if probe:button("test",t("test"),180,y+410,259,2)
				button("close",t("back"),180,bottom-59)
			"test":
				label(t("test_info"),180,y+97,14)
				label(t("billing"),180,y+177,19)
				label(t(probe.billing_state),180,y+223,16,MINT)
				label(t("ads"),180,y+302,19)
				button("watch",t(probe.video_state),180,y+375)
				button("close",t("back"),180,bottom-59)
			"album":
				if s.photos.is_empty():label(t("empty"),180,y+221)
				for i in range(s.photos.size()):
					var x := 105+150*(i%2)
					var b := y+71+(i/2)*135
					plaque(x-66,b,132,126,PAPER,WINE)
					pic(HOUSE,x-53,b+1,106,92)
					if i==1:pic(GOAT,x-30,b+41,53)
					elif i in [2,3]:item(i+2,x,b+47,44)
					else:actor(1,x,b+89,.41,1,.5)
					label(t("age")%Life.AGES[i],x,b+105,14,INK,116)
					hit("photo_"+str(i),x-66,b,132,126,t("age")%Life.AGES[i])
				small("close",t("back"),180,bottom-48)
			"memories":
				if s.memories.is_empty(): label(t("empty_mem"),180,y+208,14)
				for i in range(mini(5,s.memories.size())):
					var m:Array = s.memories[s.memories.size()-1-i]
					var who:int = 3 if m[0]==6 else (4 if m[1].begins_with("visit") else 2)
					var v := y+105+87*i
					draw_texture_rect_region(FACES,Rect2(23,v-29,48,54),Rect2(0,who*216,192,216))
					label(t(["","", "bir","raju","friend"][who])+"  ·  "+t("age")%m[0],200,v-14,13,GOLD,239)
					label(t(m[1]),200,v+12,14,PAPER,245)
					stroke(36,v+40,322,v+40,PINE)
				small("close",t("back"),180,bottom-46)
			"visitors":
				actor(4,178,y+314,1.48,1,.7)
				label(t("visit"+str(s.visits-1)),180,y+358,16)
				button("visitor",t("take")+"  ·  "+money(15),180,bottom-71)
			"reset":
				label(t("reset"),180,y+177,18,PAPER,293)
				label(t("lost"),180,y+227,14,PAPER,280)
				button("clear",t("restart"),180,y+331,273,3)
				button("home",t("keep"),180,y+407,273)
	else:
		actor(0,112,y+282,1.33,1)
		actor(1,244,y+282,1.0,1)
		pic(TIN,132,y+237,96)
		label(t("away2")%s.away,180,y+365,19)
		button("collect",t("take"),180,bottom-85)
