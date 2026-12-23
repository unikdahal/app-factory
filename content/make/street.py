import json
old=json.load(open('content/street.json'))
S={}
def sc(name,place,hour,music,*lines,**acts):
    S[name]=dict(place=place,hour=hour,music=music,lines=list(lines))
    late=acts.pop('late',None)
    if late: S[name]['late']=late      # who is not there yet when the scene begins
    if acts: S[name]['acts']=acts      # what people do from the first moment on
def ask(q,*opts): return dict(ask=q,options=[dict(say=o[0],does=o[1],then=list(o[2:])) for o in opts])
def n(t,**k): return dict(note=t,**k)
def show(what,t=""): return dict(show=what,text=t)
def L(who,face,text,act="",**k): 
    d=[who,face,text]
    x=dict(k)
    if act: x['act']=act
    if x: d.append(x)
    return d

# ---------------------------------------------------------------- 1
sc("intro","pitch","gold","tense",
 n("The last evening of May. A street with no name on any map."),
 L("bablu",3,"Last ball! Four to win. And our batter just hurt his hand."),
 L("rafi",1,"Then it's over. Nobody beats me in this street. Two summers now.","crossed"),
 L("bablu",0,"Hey. You by the wall. You carry a bat. Can you use it?","point"),
 L("rafi",1,"Him? He moved here on Tuesday. Look at that bat. It's older than he is."),
 L("you",5,"Bowl.","bat"),
 L("bablu",1,"Ha! I like you. Wait for the ball. Hit it where it wants to go."))
sc("intro_won","pitch","gold","warm",
 L("bablu",4,"FOUR! Rafi lost! Say it with me: Rafi! Lost!","cheer"),
 L("rafi",5,"One ball. One. Come back tomorrow and do it again.","point"),
 L("bablu",1,"I'm Bablu. From today you bat and I run for you. Deal?"),
 L("you",1,"Deal."),
 L("bablu",3,"Wait. The tape is coming off your bat. There are letters under it."),
 show("bat","Burned into the wood, very old: M + R"),
 L("bablu",0,"M and R. Who is that?"),
 L("you",3,"I don't know. I found it in a trunk. The trunk was locked."))
sc("intro_lost","pitch","gold","soft",
 L("rafi",1,"Told you. Go home, new kid.","crossed"),
 L("bablu",0,"Don't listen. Your swing is good. Your timing was a blink away."),
 L("bablu",1,"I'm Bablu. From today you bat and I run for you. We'll get him."),
 L("you",5,"Tomorrow. Same place."),
 L("bablu",3,"Wait. The tape is coming off your bat. There are letters under it."),
 show("bat","Burned into the wood, very old: M + R"),
 L("bablu",0,"M and R. Who is that?"),
 L("you",3,"I don't know. I found it in a trunk. The trunk was locked."))
sc("e1","pitch","day","warm",
 L("bablu",1,"House rules. The new one bats until he is out. His friend runs with him."),
 L("small",5,"And we bowl! We beat Rafi once!"),
 L("bablu",0,"It rained that day, Chotu. Nobody could see."),
 L("small",4,"We still beat him!","cheer"))
sc("e1_won","roof","dusk","soft",
 n("The roof is the only room in the house where nobody asks questions."),
 L("sister",1,"I made a book. Every run you make, I write down. Forever.","book"),
 L("you",1,"Forever is long, Asha."),
 L("sister",0,"Then don't be boring. What's that on the bat?"),
 ask("The letters. What do you tell her?",
  ("\"Look. M plus R.\"",{"asha":1,"told_asha":1}, L("you",0,"M plus R. It was in the trunk under the stairs.","bat"), L("sister",3,"Father's trunk? He says there are only papers in it.")),
  ("\"Nothing. Old scratches.\"",{"asha":-1}, L("you",0,"Nothing. Old scratches."), L("sister",5,"You're bad at lying. I'm writing that down too.","book"))),
 L("sister",0,"You know what Father's first name is?"),
 L("sister",3,"Mohan. With an M."))
# ---------------------------------------------------------------- 2
sc("e2","shop","day","warm",
 L("uncle",1,"Two teas, much sugar. You are the one who hit Rafi for four?","tea"),
 L("sunny",1,"Luck. I bowl next. My balls come so slowly that people fall asleep.","crossed"),
 L("uncle",0,"Let me see that bat, son. My eyes are not good any..."),
 L("uncle",3,"...Where did you get this?"),
 L("you",0,"At home. Do you know it?"),
 L("uncle",2,"No. No, I don't. Drink your tea. It's getting cold.","away"),
 L("bablu",0,"He dropped a glass. Das never drops a glass."))
sc("e2_won","shop","gold","tense",
 L("bablu",3,"That was the best shot I ever... oh no."),
 show("window","Uncle Das's window. It was the only one with colored glass."),
 L("bablu",3,"He's coming. We can be at the end of the lane in ten seconds!","point"),
 ask("The window is broken. Nobody saw who did it.",
  ("Stay",{"owned":1,"rafi":1,"das":2}, L("you",2,"It was me. I'll pay for it."), L("uncle",0,"With what? Air? ... You stayed. Mohan would have stayed too."), L("you",3,"What did you say?"), L("uncle",5,"I said no more balls over my roof! Go home!","point")),
  ("Run",{"ran":1,"rafi":-1}, n("You run. Behind you, Uncle Das shouts a name. It isn't yours."), L("uncle",5,"Rafi! I know it was you! It is always you!","point"), L("rafi",3,"What? I wasn't even here!"))),
 L("bablu",0,"New rule tomorrow, I'm sure of it. Everything over a roof is out."),
 late=["uncle","rafi"])
# ---------------------------------------------------------------- 3
sc("e3","pitch","gold","warm",
 L("uncle",5,"One ball over a roof and I keep it. And you're out. My rule.","crossed"),
 L("rafi",5,"Someone broke that window and I swept the glass.","crossed",**{"if":"ran"}),
 L("rafi",0,"You told him it was you. Why? He would never have known.",**{"if":"owned"}),
 L("you",0,"I would have known.",**{"if":"owned"}),
 L("sister",1,"Mother says be home before dark. I say make a full page.","book"),
 L("bablu",0,"Keep it on the ground today. No sixes. Not one."))
sc("e3_won","roof","night","tense",
 L("mother",0,"You are late. Your food was hot an hour ago. So was your father."),
 L("father",0,"Your teacher called. The exam is in three weeks. She says you... ","crossed"),
 L("father",3,"What is that in your hand?"),
 n("He doesn't look at you. He looks at the bat, for a very long time."),
 ask("Father has seen the bat.",
  ("\"Is it yours?\"",{"asked":1,"father":1}, L("you",0,"Is it yours? There's an M on it."), L("father",2,"It belonged to somebody I used to know.","away")),
  ("Hold it out to him",{"father":1,"gave":1}, L("you",2,"I'm sorry. I took it without asking.","bat"), n("His hand comes up. It closes around the handle as if it had never let go."), L("father",2,"It's lighter than I remember.","bat"))),
 L("father",5,"It goes back into the trunk. Tonight. And you will not ask me about it."),
 n("You hear the key turn twice."))
# ---------------------------------------------------------------- 4
sc("e4","pitch","morning","warm",
 L("bablu",3,"Where is the bat?"),
 L("you",2,"Locked up."),
 L("bablu",0,"All right. Uncle Das gave me this. It's part of a door."),
 L("girl",1,"You want to face me with a door? I'm Tara. My balls bend.","crossed"),
 L("bablu",0,"Watch her line in the air. Then choose your side. It's heavy, start early."))
sc("e4_won","wall","day","soft",
 L("girl",1,"With a door. I'll never hear the end of it."),
 L("girl",0,"Bablu told me about your letters. My grandfather kept every newspaper."),
 show("photo","\"Two boys, one bat. The city has not seen an opening pair like this.\""),
 L("you",3,"That's... that could be me."),
 L("girl",0,"It's twenty-two years old. It's not you. Who do you look like?"),
 L("you",2,"My father."),
 L("girl",3,"And the other one? Look at his eye. I've seen that man. This week."))
# ---------------------------------------------------------------- 5
sc("e5","wall","morning","tense",
 L("bablu",3,"Don't turn around. White shirt. By the wall."),
 L("you",0,"Who is he?"),
 L("bablu",0,"Coach Rana. The school team. One bad eye, and he sees more than all of us."),
 L("bablu",3,"He never comes to this street. People say he crosses the road to avoid it."),
 L("you",5,"Then why is he here today?"))
sc("e5_won","wall","gold","tense",
 L("coach",0,"You wait for the ball. Who taught you that?","crossed"),
 L("you",0,"Nobody."),
 L("coach",0,"Somebody did. It is in the wrists. It can't be learned from nobody."),
 L("coach",3,"They tell me you had another bat. With letters."),
 ask("What do you tell him?",
  ("\"It's my father's. Mohan.\"",{"coach":1,"told_coach":1}, L("you",0,"It's my father's. His name is Mohan."), L("coach",2,"I know what his name is.","away")),
  ("\"Who is R?\"",{"coach":1,"asked_coach":1}, L("you",5,"Who is R?"), L("coach",2,"Somebody who waited at a station. A long time ago.","away"))),
 L("coach",5,"Tell him nothing. Or tell him Rana still has the ticket."),
 L("bablu",3,"What ticket?"),
 n("But he was already walking, fast, like a man who has said too much."))
# ---------------------------------------------------------------- 6
sc("e6","pitch","day","tense",
 L("neel",1,"So this is it? My shoes will never be white again.","hips"),
 L("neel",0,"Neel. I open for the school. Coach says there's one free place this year."),
 L("neel",1,"One. For the whole street. He'll pick on the last Saturday of summer."),
 L("bablu",3,"One? He only takes one?"),
 L("neel",0,"I came to see who it won't be."),
 L("you",5,"Then look closely."))
sc("e6_won","wall","dusk","sad",
 n("Rafi sits alone on the wall. He doesn't move when you come."),
 L("rafi",0,"Did you hear? One place.","sit"),
 L("you",0,"I heard."),
 L("rafi",2,"The school gives a bed with it. We're leaving in autumn. My father found work, far away.","sit"),
 L("rafi",2,"With the bed I could stay. Nobody knows. I only play like a king so nobody asks.","sit"),
 ask("What do you say to Rafi?",
  ("\"I'll tell nobody.\"",{"rafi":1,"kept_secret":1}, L("you",0,"I'll tell nobody."), L("rafi",0,"And you won't play worse because of it. Promise that too.","sit"), L("you",5,"I promise.")),
  ("\"Then train with me.\"",{"rafi":2,"trained_rafi":1}, L("you",1,"Then train with me. Every morning at six."), L("rafi",3,"You'd help me take your place?"), L("you",1,"If you can."))),
 L("rafi",1,"You're strange, new kid."),
 L("rafi",0,"The night your window broke... thanks for telling him.",**{"if":"owned"}),
 L("rafi",0,"I know about the window, you know. I always knew.",**{"if":"ran"}),
 rafi="sit")
# ---------------------------------------------------------------- 7
sc("e7","roof","night","soft",
 n("Tomorrow at eight: the exam. Tomorrow at ten: Tara's team."),
 L("sister",0,"You've been on the same page for an hour. I counted."),
 ask("It's late. One candle left.",
  ("Study",{"studied":1,"mother":1,"father":1}, n("You study until the numbers swim. Somebody puts tea next to you. The steps are heavy. Not Asha's.")),
  ("Practice the shot that didn't work",{"tired":1,"practiced":1}, n("You swing at nothing in the dark, a hundred times."))),
 L("father",0,"Your top hand is too tight."),
 L("you",3,"...What?"),
 L("father",0,"Hold it like a small bird. So it can't fly, and so it can't be hurt.","show"),
 n("He takes your wrists and moves them, one finger wide. The swing makes no sound any more."),
 L("father",2,"Go to sleep.","away"),
 L("sister",3,"How does he know that?"),
 late=["father"],you="sit")
sc("e7_won","home","day","warm",
 L("mother",1,"Seventy-one. I had them read it to me twice.",**{"if":"studied"}),
 L("mother",0,"Fifty-two. It's enough. Barely, but it's enough.",**{"if":"!studied"}),
 L("you",1,"And we won."),
 L("mother",0,"I know. The whole lane knows. Your father was at the corner."),
 L("you",3,"He was watching?"),
 L("mother",0,"He was buying onions. For forty minutes. We have onions."),
 L("mother",2,"He used to run down this very step, you know. With white shoes. Don't tell him I said it."))
# ---------------------------------------------------------------- 8
sc("e8","shop","rain","sad",
 L("uncle",0,"It has rained all night. The ground will hold the ball like glue.","crossed"),
 L("sunny",1,"My kind of day. Slow ball, slow ground. Good night!"),
 L("bablu",0,"You'll need to hit it properly today. And we'll have to run."),
 L("uncle",0,"Win, and I'll tell you a story. I've kept it in this shop for twenty-two years."))
sc("e8_won","shop","dusk","sad",
 L("uncle",0,"They sat where you sit. Mohan and Rana. They had one bat because they had money for one.","tea"),
 L("uncle",1,"M at the handle, R at the handle. When one was out, the other was already walking in."),
 L("uncle",0,"Then came the letter. The state trial, both of them. A train at six in the morning."),
 show("ticket","Two tickets. Seat 14 and seat 15."),
 L("uncle",2,"Rana stood on the platform until the train moved. Then he jumped on. Alone."),
 L("you",3,"And my father?"),
 L("uncle",2,"He never came. He never said why. Rana played badly that day. They took neither."),
 L("bablu",2,"So they never spoke again?"),
 L("uncle",0,"Twenty-two years. In the same town. Do you know how hard that is?"),
 ask("What do you think?",
  ("\"He was afraid.\"",{"thinks_afraid":1,"das":1}, L("you",0,"Maybe he was afraid."), L("uncle",0,"That is what Rana thinks. I sold your father his shoes. I never saw him afraid.")),
  ("\"Something happened.\"",{"thinks_reason":1,"das":2}, L("you",5,"Something happened. He wouldn't just stay away."), L("uncle",1,"Good. You're the first one in twenty-two years who says so."))))
# ---------------------------------------------------------------- 9
sc("e9","pitch","gold","tense",
 L("bablu",5,"One place. You knew it, and you talked to Rafi about it. Not to me.","crossed"),
 L("you",3,"Who told you?"),
 L("bablu",2,"Neel. NEEL told me. I had to hear it from the shoes!"),
 L("bablu",2,"I run for you every day. Did you ever ask if I want to be picked?"),
 ask("Bablu is right.",
  ("\"I should have asked.\"",{"bablu":2,"said_sorry":1}, L("you",2,"No. I never asked. I should have."), L("bablu",2,"...Yes. You should have.","away")),
  ("\"I didn't want to hurt you.\"",{"bablu":-1}, L("you",0,"I didn't want to hurt you."), L("bablu",5,"Well, that worked very well.","away"))),
 L("boy",0,"Are we playing or are you two getting married?"),
 L("bablu",5,"We're playing. I'll run. Just don't talk to me."))
sc("e9_won","roof","night","soft",
 L("bablu",0,"I counted. I ran more than you today.","sit"),
 L("you",1,"You always do.","sit"),
 L("bablu",0,"I do want it. The white shirt. I just thought it was silly to say it.","sit"),
 L("bablu",1,"If it's you, I'll be so angry. For a week. Then I'll carry your bag.","sit",**{"if":"said_sorry"}),
 L("bablu",0,"If it's you, I'll be angry for a month. You still owe me a sorry.","sit",**{"if":"!said_sorry"}),
 L("you",2,"Sorry.","sit",**{"if":"!said_sorry"}),
 L("bablu",3,"Shh. There's a light. Somebody is at the trunk."),
 n("Down on the stairs sits your father, with a key in his hand and the trunk wide open."),
 bablu="sit",you="sit")
# ---------------------------------------------------------------- 10
sc("e10","roof","night","sad",
 L("father",0,"Sit down. You asked me once if the bat is mine.",**{"if":"asked"}),
 L("father",0,"Sit down. You gave me the bat back without a word. I owe you some.",**{"if":"!asked"}),
 L("father",0,"I was on the stairs with my bag. Five in the morning. White shoes.","sit"),
 L("father",2,"My own father had fallen. At the bottom, in the dark. He couldn't speak.","sit"),
 L("father",2,"There was no phone in this street. I carried him. Four kilometers.","sit"),
 L("father",0,"When I sat down in the hospital, I heard the six o'clock train.","sit"),
 L("you",2,"Why didn't you tell Rana?"),
 show("letters","Eleven letters. All of them came back. Not one was opened."),
 L("father",2,"I wrote to him. Eleven times. Then I took a safe job and locked the trunk.","sit"),
 ask("Eleven closed letters.",
  ("\"Let me take them to him.\"",{"carry":1,"father":1}, L("you",5,"Let me take them to him."), L("father",3,"...You would do that?"), L("you",1,"I have a match on Friday. He'll be there.")),
  ("\"You take them to him.\"",{"father_goes":1}, L("you",5,"You take them to him. You carried a man four kilometers. You can carry this."), n("He laughs. It's the first time you have heard it on this roof."))),
 L("father",1,"The tape is old. Give it here. I'll do it properly.","bat"),
 father="sit",you="sit")
sc("e10_won","home","dusk","warm",
 L("sister",4,"He clapped! Father clapped! Twice! I wrote it down!","cheer"),
 L("mother",1,"Three times. I was there too."),
 L("sister",0,"Tomorrow Neel's whole team comes. And the coach."),
 L("mother",0,"Here. It was your father's. I took it in at the sides. I've been sewing at night."),
 show("shirt","A white shirt, a little yellow, twenty-two years old. It fits."),
 L("you",3,"When did you...?"),
 L("mother",2,"The day you came home with that bat."))
# ---------------------------------------------------------------- 11
sc("e11","wall","morning","tense",
 L("neel",5,"Today I'm not here to look. Today I'm here to win.","hips"),
 L("coach",0,"Two overs. No talking. I'm not here for stories.","crossed"),
 L("you",5,"I have something for you first. It's from Mohan.","letters",**{"if":"carry"}),
 L("father",0,"Rana.",**{"if":"father_goes"}),
 L("coach",3,"...Mohan.",**{"if":"father_goes"}),
 L("father",0,"I don't want anything. Only that you read them.","letters",**{"if":"father_goes"}),
 show("letters","Eleven letters, tied with the string of a kite."),
 L("coach",5,"Play. PLAY! What are you all looking at?","point"))
sc("e11_won","wall","gold","sad",
 n("He has read them all. Some of them twice. He missed half the match."),
 L("coach",2,"I thought he was afraid. I told everybody he was afraid.","letters"),
 L("coach",2,"I sent the first one back. After that it was easier to send them all back.","sit"),
 L("you",0,"He isn't angry."),
 L("coach",2,"That's worse.","sit"),
 ask("The coach looks old today.",
  ("\"He's on the roof every night.\"",{"coach":1,"sent_coach":1}, L("you",1,"He's on our roof every night. The door is open."), n("He nods. He nods for quite a long time.")),
  ("Sit down next to him",{"coach":1,"sat":1}, n("You sit. Nobody says anything. A kite moves in the wires."))),
 L("coach",5,"Saturday. One place. I don't give it away for letters.","crossed"),
 L("coach",0,"I give it to the one who bats best. Tell that to Rafi too."))
# ---------------------------------------------------------------- 12
sc("e12","pitch","gold","tense",
 n("The last Saturday of summer. Nobody in the lane has gone to work."),
 L("sister",4,"There are people on ROOFS!","point"),
 L("rafi",0,"I trained at six. Every morning. You know, because you were there.",**{"if":"trained_rafi"}),
 L("rafi",0,"You kept quiet. I checked. Nobody knows.",**{"if":"kept_secret"}),
 L("rafi",5,"Don't you dare bowl me... don't you dare play softly today."),
 L("you",5,"Bowl as fast as you can."),
 L("rafi",1,"I always do."),
 L("bablu",1,"I'm at the other end. Just shout and I run."))
sc("e12_won","pitch","dusk","hope",
 L("rafi",2,"Good. ... Good. It was good.","away"),
 L("coach",0,"Monday, seven o'clock. You know who you are."),
 L("coach",0,"And I found something when I cleaned my house."),
 show("ticket","Two tickets, twenty-two years old. Seat 14 and seat 15."),
 L("coach",2,"I always had two. I went to that station for two people."),
 L("father",0,"Rana. What are you doing?"),
 L("coach",5,"What I should have done. The school gives one place. I give the second. From my own pay."),
 L("coach",0,"Seat 14 is yours. Who sits in seat 15?"),
 ask("One friend goes with you. One stays.",
  ("Bablu",{"took":"bablu","took_bablu":1}, L("you",1,"Bablu."), L("bablu",3,"Me? ME?!"), L("rafi",1,"Right choice. He runs like three people."), L("rafi",0,"I'll write. You'd better open the letters."), L("bablu",2,"I'll carry your bag anyway. Both bags.")),
  ("Rafi",{"took":"rafi","took_rafi":1}, L("you",1,"Rafi. He needs the bed."), L("rafi",3,"You... why?"), L("bablu",2,"...It's all right. No, it is. Somebody has to beat Chotu's team."), L("bablu",5,"But every Sunday you're here. Every one. Or I send your letters back."), L("rafi",2,"I won't forget this. Not in twenty-two years."))),
 L("father",1,"Opening pair, Rana?"),
 L("coach",1,"My knees are finished, Mohan."),
 L("father",1,"Mine too. One over."))
sc("end","roof","night","hope",
 n("That night two old men play one over in the dark. Nobody writes down the score."),
 L("sister",0,"I do. I write down everything.","book"),
 L("sister",3,"There's one more thing. When I tied the letters, I counted them."),
 L("sister",3,"Father wrote eleven. In the trunk there are twelve."),
 show("letter12","The twelfth has a different hand, and a stamp from another country. It was opened long ago."),
 L("sister",0,"It's from someone who was at that trial. It starts: \"You were both picked.\""),
 n("Monday. Seven o'clock. Seat 14."))
for m_ in list(S):
    pass

# ---------------------------------------------------------------- in the middle of a match
sc("e7_mid","pitch","day","tense",
 L("bablu",0,"Drink something. You're white like flour."),
 L("bablu",1,"He's still at the corner. He bought more onions. Nobody needs that many onions."),
 L("you",0,"He isn't looking at the ball. He's looking at my hands."),
 L("bablu",1,"Then show him something.","point"))
sc("e11_mid","pitch","morning","sad",
 L("neel",3,"Coach? It's the break. ... Coach?"),
 L("coach",0,"Five minutes.","letters"),
 n("He doesn't look up. The third letter shakes a little. There is no wind."),
 L("neel",0,"I've never seen him sit during a match. What is in those letters?"),
 L("you",0,"Twenty-two years."),
 L("neel",0,"... I'll tell them we need ten minutes. My shoe is broken. Look. Broken."))
sc("e12_mid","pitch","gold","hope",
 n("Halfway. Father walks onto the pitch. In front of everybody. With a glass of water and a roll of tape."),
 L("father",0,"Give me the bat. The tape is loose again.","bat"),
 L("father",1,"M and R. There is still room under here. For whoever plays with it now."),
 ask("He gives you his old pocket knife. What do you write?",
  ("One letter. Mine.",{"carved_me":1}, L("father",1,"Good. It's yours. It was always going to be yours.","bat")),
  ("All our letters",{"carved_all":1,"bablu":1,"rafi":1}, L("father",3,"All of them? You'll need a longer bat."), L("bablu",4,"B! Make the B big!"))),
 L("father",0,"Now forget all of us. There is only the ball."))

# ---------------------------------------------------------------- talks: nobody has to hear them. They open one after the other.
T=[]
def talk(name,after,who,title,place,hour,music,*lines,**acts):
    sc(name,place,hour,music,*lines,**acts); T.append(dict(id=name,after=after,who=who,title=title))
talk("t_bablu",1,"bablu","The map of the street","wall","day","warm",
 L("bablu",1,"You need a map. I am the map. That's Das, tea and secrets. That's Tara, never bet against her."),
 L("bablu",0,"That door is Rafi's. Don't knock. He comes out by himself or he doesn't come out."),
 L("you",1,"And you?"),
 L("bablu",1,"I live everywhere. My mother cooks for four houses, so I have four dinners."),
 ask("\"What do you miss from your old street?\"",
  ("\"My friends.\"",{"bablu":1}, L("you",2,"My friends. We said we'd write."), L("bablu",0,"And?"), L("you",0,"It's been a week."), L("bablu",1,"Then it's their turn. Until then you have me. I'm loud, you'll hardly notice they're gone.")),
  ("\"Knowing every corner.\"",{"bablu":1,"corners":1}, L("you",0,"Knowing every corner."), L("bablu",4,"That I can fix! By Friday you'll know which dog bites and which dog only talks.","cheer"))),
 L("bablu",0,"I've never had a friend who stays, you know. Everybody rents here. So. Don't be boring, and don't move away."))
talk("t_golu",2,"sunny","Why Golu bowls so slowly","shop","day","soft",
 L("sunny",1,"You want to know why I'm slow. Everybody wants to know. It costs one tea.","crossed"),
 L("you",1,"Here."),
 L("sunny",0,"My grandfather loved this game, but he had no breath left. So I bowled to him slowly. Every evening.","tea"),
 L("sunny",1,"He couldn't run, so he hit everything along the ground. I had to find a way to get him out."),
 L("sunny",0,"So the ball had to do the work. Dip. Turn. Stop. He was so proud when I finally got him."),
 L("you",0,"Where is he now?"),
 L("sunny",2,"I still bowl at the same speed. That's where he is."),
 L("sunny",1,"Tomorrow I'll get you out with it. With his greetings."))
talk("t_mother",3,"mother","Eleven boxes","home","day","soft",
 L("mother",0,"Eleven boxes, and I have opened four. If you ever marry, marry somebody who owns nothing."),
 L("you",3,"This one says: M. Do not open."),
 L("mother",0,"Then we don't open it.","crossed"),
 ask("The box is not heavy. Something in it rolls.",
  ("Put it back",{"mother":1}, L("you",0,"All right."), L("mother",1,"You're a good boy. Your sister had it open on the first evening."), L("mother",0,"It's a ball. An old red one. He told her it is for the cat. We don't have a cat.")),
  ("\"Why does he hide everything?\"",{"mother":1,"asked_mother":1}, L("you",5,"Why does he hide everything?"), L("mother",2,"He doesn't hide it from you. He hides it from himself. You two only happen to live in the same house."))),
 L("mother",0,"Give him time. He's a man who needs twenty minutes to say good morning."))
talk("t_tara",4,"girl","The hole in the wall","wall","gold","soft",
 L("girl",0,"You see this hole? That's me."),
 L("you",3,"You did that? With a ball?"),
 L("girl",0,"Two years. I asked them every week if I could play. Every week they said: maybe next week."),
 L("girl",1,"So I played with the wall. The wall never says next week."),
 L("girl",1,"One day Rafi walked past. I bowled one ball. It went around his leg and hit the bin behind him."),
 L("you",1,"What did he say?"),
 L("girl",1,"He looked at the bin for a while. Then he said: you're in my team."),
 ask("What do you say?",
  ("\"They were stupid.\"",{"tara":1}, L("you",5,"They were stupid."), L("girl",1,"Yes. But I got very, very good because of it. So: thank you, stupid people.")),
  ("\"Show me how it bends.\"",{"tara":1,"learned_bend":1}, L("you",1,"Show me how it bends."), L("girl",0,"Watch the shiny side. The ball runs away from it. ... I never told anybody that. Don't make me sorry."))))
talk("t_das",5,"uncle","The eye","shop","dusk","sad",
 L("uncle",0,"You're wondering about Rana's eye. Everybody wonders and nobody asks.","tea"),
 L("uncle",0,"One year after the train. A bad pitch, late light. The ball jumped. That was the end of it."),
 L("you",2,"He never played again?"),
 L("uncle",2,"He could have. The doctor said so. He said he had nobody to bat with."),
 L("uncle",0,"Mohan heard about it here. In this shop. He put down his glass and walked to the hospital."),
 L("you",3,"Did they talk?"),
 L("uncle",2,"He stood in front of the door for three hours. Then he came back. He paid for the tea, too."),
 L("uncle",0,"Two men with one story, and each of them has only half of it. Somebody should tell them."))
talk("t_rafi",6,"rafi","Six in the morning","pitch","morning","soft",
 n("Six o'clock. The street belongs to the crows and to one person."),
 L("rafi",0,"You came. I thought you only said it.",**{"if":"trained_rafi"}),
 L("rafi",3,"What are you doing here? Nobody is here at six.",**{"if":"!trained_rafi"}),
 L("you",1,"I couldn't sleep. Bowl me something."),
 n("Forty balls. No score, no shouting. Only the bat, the ball and somebody's radio."),
 L("rafi",0,"My father says a game doesn't fill a plate."),
 L("you",0,"And what do you say?"),
 L("rafi",2,"Nothing. He comes home at eleven with hands like stone. What should I say to him?"),
 ask("The sun comes over the roofs.",
  ("\"Invite him to a match.\"",{"rafi":1,"rafis_father":1}, L("you",1,"Invite him. Just once."), L("rafi",3,"He'd have to miss a day of work."), L("rafi",0,"... I'll ask him. Maybe. Don't look at me like that.")),
  ("Say nothing, bowl to him",{"rafi":1}, n("You take the ball and walk back. He understands. He takes the bat. He is not bad. He is not good either."), L("rafi",4,"Tell anybody how I bat and you're finished!"))))
talk("t_asha",6,"sister","The list of small lies","roof","dusk","warm",
 L("sister",1,"I'm keeping a second list. Small lies of big people. Want to hear?","book"),
 L("sister",0,"Number one. Father: \"I don't care about cricket.\" He knows your score before you're home.","book"),
 L("sister",0,"Number two. Mother: \"I'm not worried.\" She said it four times on Tuesday.","book"),
 L("sister",0,"Number three. You: \"It doesn't hurt.\"","book"),
 L("you",1,"It really doesn't."),
 L("sister",1,"Three B.","book"),
 L("you",0,"And what's your small lie?"),
 L("sister",2,"That I write all this down because it's fun."),
 L("sister",0,"In the old street I had nobody to talk to either. The book was there. Now it's a habit."),
 L("you",1,"Next match you sit in the front row."),
 L("sister",4,"I ALREADY sit in the front row!","cheer"))
talk("t_father",7,"father","Too many onions","home","dusk","warm",
 n("The kitchen window is open. Father is cooking. That happens twice a year."),
 L("father",0,"Onion soup. We have to get rid of them somehow."),
 L("you",1,"It smells good."),
 L("father",0,"The third ball of the second over. Your head fell to the left."),
 L("you",3,"You saw that? From the corner? With the onions?"),
 L("father",0,"I was choosing a big one. One looks around while choosing."),
 ask("He stirs and doesn't look at you.",
  ("\"What should I do with my head?\"",{"father":1,"head_still":1}, L("you",0,"What should I do with it? With my head?"), L("father",1,"Nothing. That is the secret. Do nothing with it. Let the ball come and stay where you are.")),
  ("\"You could just come and watch.\"",{"father":1,"invited":1}, L("you",1,"You could just come and watch. Without onions."), L("father",2,"I don't know if I can, you know. Just watch."))),
 L("father",1,"Eat. It's hot. And don't tell your mother that I put sugar in it."))
talk("t_chotu",8,"small","The captain","pitch","gold","warm",
 L("small",5,"I want to be captain. How do I do that?","hips"),
 L("you",1,"Captain of whom?"),
 L("small",0,"Of everybody smaller than me. That's two people. And a goat."),
 ask("He means it.",
  ("\"Bat last.\"",{"chotu":1,"bat_last":1}, L("you",0,"Let the others bat first. You go last."), L("small",3,"That's a terrible rule!"), L("small",0,"... That's why they'd follow me, right? ... Terrible.")),
  ("\"Learn all their names.\"",{"chotu":1}, L("you",0,"Know their names. And what each of them is good at."), L("small",4,"The goat is called Minister! He's good at eating!"))),
 L("small",0,"When you go to the school, can I have your place in the street?"),
 L("you",2,"Who says I'm going?"),
 L("small",1,"Everybody. Only you don't say it."))
talk("t_neel",9,"neel","Clean shoes","wall","dusk","sad",
 L("neel",0,"Don't laugh. My driver is late. I've been standing here for an hour.","crossed"),
 L("you",0,"I'm not laughing."),
 L("neel",0,"I have eleven bats. Three trainers. A machine that throws balls. My father bought all of it."),
 L("neel",2,"Do you know how many of my matches he has seen?"),
 L("you",0,"How many?"),
 L("neel",2,"Your father stands on a street corner with onions. I would give you all eleven bats for that."),
 ask("A car horn, far away.",
  ("\"Play with us until he comes.\"",{"neel":1,"played_neel":1}, L("you",1,"Play with us until he comes. You need dirty shoes anyway."), L("neel",3,"With you? Just like that? No score?"), n("The car waits for forty minutes. He pretends not to see it.")),
  ("\"Did you ever tell him?\"",{"neel":1}, L("you",0,"Did you ever tell him that?"), L("neel",0,"One doesn't say such things to my father. One sends him a table with numbers."), L("neel",1,"... Maybe I'll write it under the table. Very small."))),
 L("neel",5,"On the field I'm going to beat you anyway. Just so that's clear."))
talk("t_mother2",10,"mother","The girl with the tea","roof","night","hope",
 L("mother",0,"He told you about the hospital. Did he tell you who brought him tea?"),
 L("you",0,"No."),
 L("mother",1,"Of course not. He thinks that's a different story."),
 L("mother",0,"I was nineteen, it was my second week there. A boy comes in with a man on his back and mud on white shoes."),
 L("mother",0,"He sat there until noon. He didn't cry. When the train whistled, he counted something on his fingers."),
 L("mother",1,"I brought him tea. He said: too much sugar. It was the worst thank you I ever got."),
 L("you",3,"So if he had caught that train..."),
 L("mother",0,"Then he'd have a photo on a wall somewhere. And there'd be no you, no Asha and no eleven boxes."),
 L("mother",1,"I've never told him that I'm glad about that train. It isn't nice to be glad about it."),
 ask("Down in the lane a dog barks at nothing.",
  ("\"You should tell him.\"",{"mother":1,"told_train":1}, L("you",1,"You should tell him."), L("mother",2,"Maybe tonight. I'll put too much sugar in his tea and see if he understands.")),
  ("Take her hand",{"mother":1}, n("Her hand is rough from the needle. She has been sewing something at night. She won't say what."))),
 )
talk("t_imran",10,"boy","A long talk with Imran","wall","gold","soft",
 L("boy",0,"...","sit"),
 L("you",0,"...","sit"),
 n("The sun goes down a little. A goat walks past. It is Minister."),
 L("boy",0,"Good shot. Yesterday.","sit"),
 L("you",1,"Thanks.","sit"),
 n("He peels an orange, slowly, in one piece. He gives you the bigger half."),
 ask("This is the longest talk he has had all summer.",
  ("Say something",{"imran":2}, L("you",0,"Why do you never say anything?","sit"), L("boy",0,"Bablu talks. Chotu talks. Golu talks. Somebody has to listen.","sit"), L("boy",1,"I know everything about everybody here. Nobody has noticed.","sit")),
  ("Say nothing, too",{"imran":3}, n("You eat the orange. It is a very good orange."), L("boy",1,"See? That's how you do it.","sit"))),
 boy="sit",you="sit")
talk("t_coach",11,"coach","The platform","wall","night","sad",
 L("coach",0,"You want to know why I sent them back. You're too polite to ask.","sit"),
 L("coach",0,"I made four runs at that trial. Four. I kept looking to the other end, and there was a stranger."),
 L("coach",2,"On the way home I needed somebody to be angry with. He was the only one who wasn't there to answer."),
 L("you",0,"And later?"),
 L("coach",2,"Later it had been a year. Then five. You think you're keeping your pride. You're only keeping the cold in."),
 L("coach",0,"If you quarrel with one of those two, don't wait for the next day. The next day is where it starts."),
 ask("He turns the old ticket in his fingers.",
  ("\"He'd still open with you.\"",{"coach":1}, L("you",1,"He would still open with you. Tomorrow, if you asked."), L("coach",1,"With these knees? We'd be run out before the first ball.")),
  ("\"Why do you still have the ticket?\"",{"coach":1,"ticket_why":1}, L("you",0,"Why do you still have the ticket?"), L("coach",0,"Tickets. ... Go home, boy. It's late. I said nothing."))),
 coach="sit",you="sit")
talk("t_bag",12,"bablu","Two bags","roof","dusk","hope",
 L("bablu",3,"What does one take to a school? I've packed a ball, a pan and a second ball.",**{"if":"took_bablu"}),
 L("you",1,"Shirts?",**{"if":"took_bablu"}),
 L("bablu",3,"SHIRTS!",**{"if":"took_bablu"}),
 L("bablu",0,"My mother cooked for four houses today and cried in all four of them. I'll write to her every day.",**{"if":"took_bablu"}),
 L("bablu",0,"I came to carry your bag. I practiced with a bag of rice.",**{"if":"took_rafi"}),
 L("you",2,"Bablu...",**{"if":"took_rafi"}),
 L("bablu",1,"Don't. I'll be in that school one day. Through the front door or over the wall.",**{"if":"took_rafi"}),
 L("bablu",0,"And you two win something until then. So it's worth climbing.",**{"if":"took_rafi"}),
 L("bablu",0,"You know what I told you by the wall? That nobody stays here?"),
 L("bablu",2,"It's different when it's not them who leave."),
 L("you",0,"The first letter comes on Friday."),
 L("bablu",1,"I'll open it. I'm not a coach."))
talk("t_stamp",12,"sister","The stamp","roof","night","tense",
 L("sister",5,"I've looked at the twelfth letter with the big glass. Do you want to know something strange?","book"),
 L("sister",0,"\"You were both picked.\" That's what it says. But the coach said they took neither."),
 L("you",3,"So somebody lied."),
 L("sister",0,"Look at the stamp. It was sent three days after the trial. From another country. By one of the judges.","book"),
 L("sister",3,"And it was opened. With a knife, very clean. Father tears his letters. Mother uses a spoon."),
 L("you",3,"Then who opened it?"),
 L("sister",0,"Who in this street gets everybody's post, because the postman drinks his tea there?"),
 n("Below, in the lane, the light in the tea shop goes out. A little too quickly."),
 L("sister",3,"I'm staying here. You go to that school. Between us we have both ends of it."))

# after a lost match one short line, so that losing is part of the story too
LOST={"e1":L("small",4,"We beat him! We beat EVERYBODY!","cheer"),"e2":L("sunny",1,"See? Everybody falls asleep."),"e3":L("sister",0,"Half a page. I leave the rest free for tomorrow.","book"),"e4":L("girl",0,"Not bad for a door. Again?"),
"e5":L("bablu",0,"He's still there. He saw it. He didn't leave. That's good, I think."),"e6":L("neel",1,"As I thought. My shoes were wasted on this."),"e7":L("girl",1,"You bat like someone who hasn't slept."),"e8":L("uncle",0,"No win, no story. The kettle is still hot. Go back out."),
"e9":L("bablu",5,"I ran. You didn't look. Again."),"e10":L("father",0,"Your top hand. Like a small bird. Again."),"e11":L("coach",0,"I didn't see it. I was reading. So it doesn't count. Again."),"e12":L("rafi",0,"No. Not like this. You weren't ready. One more. For both of us.")}
PL={"e1":("pitch","day"),"e2":("pitch","day"),"e3":("pitch","gold"),"e4":("pitch","morning"),"e5":("pitch","morning"),"e6":("pitch","day"),"e7":("pitch","day"),"e8":("pitch","rain"),"e9":("pitch","gold"),"e10":("pitch","dusk"),"e11":("pitch","morning"),"e12":("pitch","gold")}
for k,v in LOST.items(): sc(k+"_lost",PL[k][0],PL[k][1],"soft",v)

B=lambda when,who,face,text,**k: dict(when=when,who=who,face=face,text=text,**k)
M=[
 dict(id="e1",name="The new kid",vs="small",need=7,balls=6,outs=2,flight=1120,level=0.0,kinds=[0],goal=["fours",1],coins=40,hour="day",tease="Whose letters are on the bat?",
  beats=[B("start","bablu",1,"Slow balls today. Wait for it!"),B("out","small",4,"HE'S OUT! HE'S REALLY OUT!"),B("four","bablu",4,"That's how we do it!")]),
 dict(id="e2",name="Tea with much sugar",vs="sunny",need=11,balls=9,outs=2,flight=1060,level=.04,kinds=[0,3],goal=["fours",2],coins=50,hour="day",tease="Why did Uncle Das drop the glass?",
  beats=[B("start","sunny",1,"Good night, new kid!"),B("ball4","uncle",3,"Mind my window!"),B("six","uncle",5,"MY WINDOW!"),B("need6","bablu",3,"Six more! Breathe!")]),
 dict(id="e3",name="Under Uncle's window",vs="boy",need=15,balls=12,outs=3,flight=1040,level=.08,kinds=[0,1,3],goal=["perfect",2],coins=60,hour="gold",rule="roof",tease="What happens when Father sees the bat?",
  beats=[B("start","uncle",5,"On the ground! ON THE GROUND!"),B("roof","uncle",5,"Out! And the ball stays with me!"),B("four","uncle",1,"That one I liked."),B("ball8","sister",1,"The page is almost full!")]),
 dict(id="e4",name="A piece of a door",vs="girl",need=17,balls=12,outs=3,flight=1020,level=.12,kinds=[1,2],goal=["fours",2],coins=70,hour="morning",bat="door",tease="Who is the second boy in the photo?",
  beats=[B("start","girl",1,"Knock, knock."),B("four","girl",3,"With a DOOR?"),B("out","girl",1,"Nobody home."),B("need6","bablu",4,"The door is winning!")]),
 dict(id="e5",name="The man at the wall",vs="sunny",need=20,balls=12,outs=3,flight=985,level=.16,kinds=[0,1,2,3],goal=["sixes",1],coins=80,hour="morning",guest="coach",tease="What ticket does the coach still have?",
  beats=[B("start","bablu",3,"He's watching. Don't look at him."),B("ball3","coach",0,"..."),B("six","bablu",4,"He wrote something down!"),B("out","bablu",2,"He's still writing. Is that good?")]),
 dict(id="e6",name="White shoes",vs="neel",need=21,balls=12,outs=3,flight=950,level=.21,kinds=[0,1,2],goal=["perfect",3],coins=100,hour="day",tease="Why does Rafi need the place so badly?",
  beats=[B("start","neel",1,"I'll be gentle."),B("four","neel",5,"The ground is bad. That's all."),B("six","rafi",4,"Did you see his FACE?"),B("out","neel",1,"As I thought.")]),
 dict(id="e7",name="Onions",vs="girl",need=26,balls=15,outs=3,flight=935,level=.24,kinds=[1,2,3],goal=["fours",4],coins=110,hour="day",guest="father",tease="How does Father know how to hold a bat?",
  beats=[B("start","girl",0,"You look tired.",**{"if":"tired"}),B("start","girl",1,"How was the exam?",**{"if":"!tired"}),B("ball5","bablu",3,"Your father is at the corner. With onions."),B("perfect","bablu",4,"Your hands! What did you do to your hands?")]),
 dict(id="e8",name="After the rain",vs="sunny",need=23,balls=15,outs=3,flight=960,level=.24,kinds=[0,3,1],goal=["runs",26],coins=120,hour="rain",rule="wet",tease="Why did he never come to the station?",
  beats=[B("start","sunny",1,"Slow, slower, sleeping..."),B("ball3","bablu",0,"The ground eats the ball. Call me and I'll run!"),B("need6","uncle",0,"I'm putting the kettle on.")]),
 dict(id="e9",name="Don't talk to me",vs="boy",need=25,balls=15,outs=3,flight=915,level=.27,kinds=[0,1,2,3],goal=["clean",1],coins=130,hour="gold",tease="Who opened the trunk?",
  beats=[B("start","bablu",5,"..."),B("four","bablu",5,"Fine. That was good. FINE."),B("run","bablu",0,"I'm running! I'm not talking!"),B("need6","bablu",3,"Six! Come on! ... I'm still angry!")]),
 dict(id="e10",name="Like a small bird",vs="girl",need=32,balls=18,outs=4,flight=905,level=.29,kinds=[1,2,3,4],goal=["perfect",4],coins=150,hour="dusk",guest="father",tease="Will Rana read the letters?",
  beats=[B("start","father",0,"The top hand."),B("perfect","father",1,"Yes. Like that."),B("out","father",0,"It happens. Look up."),B("need6","father",3,"Come on. Come ON!")]),
 dict(id="e11",name="Eleven letters",vs="neel",need=33,balls=18,outs=4,flight=880,level=.31,kinds=[0,1,2,4,5],goal=["sixes",3],coins=170,hour="morning",guest="coach",tease="Only one place. Who gets it?",
  beats=[B("start","bablu",3,"He's opening the first one."),B("ball6","bablu",3,"He's on the fifth letter. He isn't watching!"),B("six","neel",5,"Again! Give me the ball again!"),B("ball12","bablu",0,"He stopped reading. He's just sitting there.")]),
 dict(id="e12",name="One of us",vs="rafi",need=34,balls=18,outs=4,flight=865,level=.33,kinds=[0,1,2,3,4,5],goal=["perfect",5],coins=250,hour="gold",guest="all",tease="Who sits in seat 15?",
  beats=[B("start","rafi",5,"As fast as I can."),B("four","rafi",0,"Good. Now the next one."),B("out","rafi",3,"Get up. It isn't over."),B("six","sister",4,"I need a bigger BOOK!"),B("need12","father",0,"Breathe. The ball will come to you."),B("last","rafi",5,"This is it, new kid.")]),
]
# what Asha writes. The first that fits is taken.
BOOK=[
 dict(id="intro",title="May 31",text="We live in a new street. My brother hit a ball with a bat that isn't ours. There are letters on it. Nobody wants to talk about them, so I started this book.",you="We live in a new street."),
 dict(id="e1",title="The new kid",text="He told me about the letters. M and R. Father's name begins with M. I'm good at this.",alt="told_asha",other="He says the letters are scratches. I asked Bablu. They are not scratches."),
 dict(id="e2",title="Tea with much sugar",text="A window broke. He stayed and said it was him. Uncle Das said Father's name by accident.",alt="owned",other="A window broke. Uncle Das thinks it was Rafi. It wasn't Rafi. I haven't said anything. Yet."),
 dict(id="e3",title="Under Uncle's window",text="Father saw the bat. He was quiet for so long that the soup got cold. He locked it away, but he held it first."),
 dict(id="e4",title="A piece of a door",text="They won with a door. Tara has a photo of Father. In it he is laughing. I had to look twice."),
 dict(id="e5",title="The man at the wall",text="The man with one eye knows Father. He has a ticket. I want to know about the ticket more than about anything."),
 dict(id="e6",title="White shoes",text="Only one can go to the school. My brother came home late and looked at the ceiling. It's about Rafi. He won't say more."),
 dict(id="e7",title="Onions",text="Father showed him how to hold a bat. FATHER. Then he bought onions for forty minutes. We have eleven onions."),
 dict(id="e8",title="After the rain",text="Two tickets. One train. One friend who didn't come. That isn't the whole story. I can feel it."),
 dict(id="e9",title="Don't talk to me",text="Bablu was angry and still ran every run. I think that's what a friend is. I underlined it."),
 dict(id="e10",title="Like a small bird",text="He carried Grandfather four kilometers. That's why. He never told anybody, because nobody asked. We asked."),
 dict(id="e11",title="Eleven letters",text="The coach read them all in one morning. Twenty-two years in one morning."),
 dict(id="e12",title="One of us",text="Seat 14 is my brother. Seat 15 is Bablu. Rafi will write. I told him how to spell our street.",alt="took_bablu",other="Seat 14 is my brother. Seat 15 is Rafi. Bablu says he's fine. I gave him my best pencil."),
 dict(id="end",title="The twelfth letter",text="Father wrote eleven. There are twelve. I haven't slept."),
]
people=dict(old['people']); people.update(sunny="Golu",girl="Tara",small="Chotu",boy="Imran",sister="Asha",coach="Coach Rana",uncle="Uncle Das",mother="Mother",father="Father")
bats=old['bats']+[]
# What one gets to know about everybody, line by line. The number is the episode after which it is known.
WHO=[
 dict(who="bablu",lines=[[0,"Runs for you. Talks for three."],[1,"Has four dinners every day."],[9,"Wants the white shirt too. Nobody ever asked him."]]),
 dict(who="rafi",lines=[[0,"Has not lost in this street for two summers."],[3,"Gets the blame for everything that breaks."],[6,"Needs the bed in the school. If he doesn't get it, he has to leave."]]),
 dict(who="sister",lines=[[1,"Your little sister. Writes everything down. Forever."],[6,"Counts the small lies of big people."],[12,"Found a letter too many."]]),
 dict(who="father",lines=[[1,"Mohan. Says he doesn't care about cricket."],[7,"Can hold a bat like a small bird. Buys onions."],[8,"Didn't come to the station, twenty-two years ago."],[10,"Carried his father four kilometers. That's why."]]),
 dict(who="mother",lines=[[3,"Sews at night. Isn't worried, she says."],[7,"Knows exactly why there are so many onions."],[10,"Brought a boy with muddy shoes a glass of tea."]]),
 dict(who="coach",lines=[[5,"Coach of the school team. One bad eye that sees everything."],[8,"The R on the bat."],[11,"Sent eleven letters back. Has now read them all."]]),
 dict(who="uncle",lines=[[2,"Tea with much sugar. Dropped a glass when he saw the bat."],[8,"Kept the story of the two in his shop for twenty-two years."],[12,"Gets everybody's post first. Interesting."]]),
 dict(who="girl",lines=[[4,"Her balls bend. She needed two years and one wall for it."]]),
 dict(who="sunny",lines=[[2,"Bowls so slowly that people fall asleep. On purpose."]]),
 dict(who="neel",lines=[[6,"Opens for the school. Has very clean shoes."],[9,"Has eleven bats and nobody who watches."]]),
 dict(who="small",lines=[[1,"Beat Rafi once. In the rain."],[8,"Captain of two people and a goat."]]),
 dict(who="boy",lines=[[3,"Imran. Says little. When he does, it lands."]]),
]
MID={"e7":8,"e11":9,"e12":9}
for m in M:
    if m["id"] in MID: m["mid"]=dict(ball=MID[m["id"]],scene=m["id"]+"_mid")
json.dump(dict(who=WHO,talks=T,title="One bat, two names",scenes=S,matches=M,book=BOOK,people=people,bats=bats),open('content/street.json','w'),ensure_ascii=False,indent=1)
words=sum(len(str(x).split()) for s in S.values() for x in s['lines']); lines=0
def walk(ls):
    global lines
    for l in ls:
        lines+=1
        t=l[2] if isinstance(l,list) else l.get('note') or l.get('text') or l.get('ask') or ''
        assert len(t)<=112,(len(t),t)
        if isinstance(l,dict) and 'options' in l:
            for o in l['options']: walk(o['then'])
for s in S.values(): walk(s['lines'])
print(len(S),'scenes',lines,'lines',sum(1 for s in S.values() for l in s['lines'] if isinstance(l,dict) and 'ask' in l),'choices',sum(len(m['beats']) for m in M),'beats')
