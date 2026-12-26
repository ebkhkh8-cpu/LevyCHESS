package com.levychess

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.animation.core.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.layout.ContentScale
import coil.compose.AsyncImage
import com.github.bhlangonijr.chesslib.Board
import com.github.bhlangonijr.chesslib.Piece
import com.github.bhlangonijr.chesslib.Square
import kotlinx.coroutines.launch

private data class Bot(val name:String,val title:String,val elo:String,val photo:String?,val intro:String,val style:String)
private enum class Screen { HOME, MODE, BOTS, GAME, MODS }
private enum class GameMode { BOT, LOCAL }
private val bots=listOf(
 Bot("Levy","GothamChess · commentator","≈ 1800","https://commons.wikimedia.org/wiki/Special:FilePath/Levy_Rozman_portrait_2023.jpg?width=320","Welcome! Show me what you've got. I'll comment on interesting moments.","Dynamic, tactical, educational"),
 Bot("Magnus","World champion · positional genius","≈ 2850","https://commons.wikimedia.org/wiki/Special:FilePath/Carlsen_Magnus.jpg?width=320","Let's play. I'll look for long-term advantages and inaccuracies.","Positional, endgame technique"),
 Bot("Hikaru","Grandmaster · speed chess","≈ 2750","https://commons.wikimedia.org/wiki/Special:FilePath/H_Nakamura.jpg?width=320","Ready? Watch out for tactics — I'll spot them quickly.","Fast, tactical, aggressive"),
 Bot("Viswanathan Anand","Former world champion","≈ 2750","https://commons.wikimedia.org/wiki/Special:FilePath/Vishy_Anand.jpg?width=320","Let's play a precise game. I enjoy clear calculation.","Universal, fast calculation"),
 Bot("Alireza Firouzja","Elite grandmaster","≈ 2750","https://commons.wikimedia.org/wiki/Special:FilePath/AlirezaFirouzja23b.jpg?width=320","Let's make this an ambitious game.","Dynamic, creative, attacking"),
 Bot("Vitti Elian","Chess creator","Community",null,"Hey! Let's have a good game.","Community profile"),
 Bot("LARPER","Practice bot · beginner","≈ 400",null,"I am still learning. This should be a relaxed game.","Intentionally weak"),
 Bot("Mittens","Cat challenge","∞",null,"Mrrp. The board belongs to me.","Chaotic challenge"),
 Bot("CHIP","Custom opponent","Custom",null,"Set my strength and let's play.","Adjustable strength")
)
private val wood=Color(0xFFF0D9B5)
private val green=Color(0xFF779556)
private val appBg=Color(0xFF20201E)
private val surfaceDark=Color(0xFF2D2D2A)
private val accent=Color(0xFFB7D66B)

class MainActivity:ComponentActivity(){
 override fun onCreate(savedInstanceState:Bundle?){super.onCreate(savedInstanceState);setContent{LevyChessApp()}}
}

@Composable private fun LevyChessApp(){
 val context=androidx.compose.ui.platform.LocalContext.current
 val engine=remember{StockfishEngine(context)}
 val scope=rememberCoroutineScope()
 var screen by remember{mutableStateOf(Screen.HOME)}
 var mode by remember{mutableStateOf(GameMode.BOT)}
 var selectedBot by remember{mutableStateOf(bots[1])}
 var chipElo by remember{mutableFloatStateOf(1200f)}
 var fen by remember{mutableStateOf(Board().fen)}
 var picked by remember{mutableStateOf<String?>(null)}
 var status by remember{mutableStateOf("Your turn")}
 var opponentLine by remember{mutableStateOf("Good luck. Let's play!")}
 var lastMoveLabel by remember{mutableStateOf("")}
 var whiteBottom by remember{mutableStateOf(true)}
 var pieceSet by remember{mutableStateOf(ModStore.loadSet(context))}
 var customSkill by remember{mutableIntStateOf(-1)}
 var showChat by remember{mutableStateOf(true)}
 var levyTapCount by remember{mutableIntStateOf(0)}
 var evilLevy by remember{mutableStateOf(false)}
 var evilMittens by remember{mutableStateOf(false)}
 val board=remember(fen){Board().apply{loadFromFen(fen)}}
 val legalMoves=remember(fen){board.legalMoves()}
 val gameOver=board.isMated||board.isStaleMate||board.isDraw
 fun startGame(nextMode:GameMode=mode){mode=nextMode;fen=Board().fen;picked=null;lastMoveLabel="";status="Game started";opponentLine=if(nextMode==GameMode.LOCAL)"Two players · pass the phone after each move." else selectedBot.intro;screen=Screen.GAME}
 fun uci(m:com.github.bhlangonijr.chesslib.move.Move):String{
  val p=when(m.promotion){Piece.WHITE_QUEEN,Piece.BLACK_QUEEN->"q";Piece.WHITE_ROOK,Piece.BLACK_ROOK->"r";Piece.WHITE_BISHOP,Piece.BLACK_BISHOP->"b";Piece.WHITE_KNIGHT,Piece.BLACK_KNIGHT->"n";else->""}
  return m.from.toString().lowercase()+m.to.toString().lowercase()+p
 }
 fun play(move:com.github.bhlangonijr.chesslib.move.Move){
  val old=Board().apply{loadFromFen(fen)}
  val capture=old.getPiece(move.to)!=Piece.NONE
  val san=uci(move)
  val promotion=move.promotion!=Piece.NONE
  val next=Board().apply{loadFromFen(fen)}
  if(!next.doMove(move,true))return
  fen=next.fen;picked=null
  status=when{next.isMated->"Checkmate";next.isStaleMate||next.isDraw->"Draw";next.isKingAttacked->"Check!";else->"Move: "+san}
  lastMoveLabel=when{next.isMated->"♛ CHECKMATE";next.isKingAttacked->"⚑ CHECK";promotion->"♕ PROMOTION";capture->"× CAPTURE";else->"✓ MOVE PLAYED"}
  if(next.isMated||next.isStaleMate||next.isDraw){opponentLine=if(next.isMated)"Checkmate." else "It's a draw.";return}
  if(mode==GameMode.LOCAL){opponentLine=if(next.sideToMove.toString()=="WHITE")"White to move. Pass the phone." else "Black to move. Pass the phone.";return}
  opponentLine=when(selectedBot.name){
   "Magnus"->listOf("Solid. I'll improve my pieces.","I see a long-term plan here.","Let's see how this endgame develops.").random()
   "Hikaru"->listOf("Interesting! There may be a tactic.","Fast moves — calculate carefully.","I'm checking the forcing lines.").random()
   "Levy"->listOf("Nice idea! What's the follow-up?","That looks like a familiar opening.","Careful — there may be a tactical detail.").random()
   "Mittens"->"Mrrp. The cat approves."
   "LARPER"->"Hmm… I need to think about that."
   else->"Interesting move. Let's continue."
  }
  scope.launch{
   val skill=if(selectedBot.name=="Levy"&&evilLevy)20 else customSkill.takeIf{it>=0}?:when(selectedBot.name){"Magnus"->18;"Hikaru"->19;"Levy"->11;"LARPER"->1;"Vitti Elian"->8;"Mittens"->20;else->((chipElo-100f)/145f).toInt().coerceIn(0,20)}
   val book=if(selectedBot.name=="Magnus")MagnusBook.moveFor(context,next.fen)else null
   val depth=when{selectedBot.name=="LARPER"->8;selectedBot.name=="CHIP"&&chipElo>=2800f->24;selectedBot.name=="Levy"&&evilLevy->24;skill>=18->20;else->16}
   val best=book?:engine.bestMove(next.fen,skill,depth)
   val fresh=Board().apply{loadFromFen(next.fen)}
   val reply=best?.let{token->fresh.legalMoves().firstOrNull{uci(it)==token}}
   if(reply==null){status="Engine unavailable — no random move was played";opponentLine="Stockfish could not return a legal move. Please check the engine files in this build.";return@launch}
   if(reply!=null){
    val botSan=uci(reply)
    val botNext=Board().apply{loadFromFen(fresh.fen)};botNext.doMove(reply,true);fen=botNext.fen
    status=selectedBot.name+" played "+botSan
    opponentLine=when{botNext.isMated->"Checkmate.";botNext.isKingAttacked->"Check! Your king is under attack.";else->listOf("Your move.","Let's see your plan.","What will you play next?").random()}
    lastMoveLabel=if(botNext.isKingAttacked)"⚑ CHECK" else "BOT MOVE · "+botSan
   }else status="No legal moves"
  }
 }
 MaterialTheme(colorScheme=darkColorScheme(primary=accent,background=appBg,surface=surfaceDark,onBackground=Color.White,onSurface=Color.White)){
  Surface(Modifier.fillMaxSize(),color=appBg){
   when(screen){
    Screen.HOME->HomeScreen({screen=Screen.MODE},{screen=Screen.MODS})
    Screen.MODE->ModeScreen({mode=GameMode.BOT;screen=Screen.BOTS},{startGame(GameMode.LOCAL)},{screen=Screen.HOME})
    Screen.BOTS->BotSelectScreen(selectedBot,chipElo,{chipElo=it},{selectedBot=it},{startGame(GameMode.BOT)},{screen=Screen.MODE})
    Screen.GAME->GameScreen(board,legalMoves,picked,{picked=it},{play(it)},selectedBot,mode,whiteBottom,{whiteBottom=!whiteBottom},status,opponentLine,lastMoveLabel,pieceSet,gameOver,{screen=if(mode==GameMode.BOT)Screen.BOTS else Screen.MODE},{startGame()},showChat,{showChat=!showChat},evilLevy,evilMittens,{ if(selectedBot.name=="Levy"){levyTapCount++;if(levyTapCount>=10){evilLevy=true;opponentLine="EVIL LEVY AWAKENED. EYE LASERS AND ELEPHANT AMBUSH."}} else if(selectedBot.name=="Mittens"){levyTapCount++;if(levyTapCount>=10){evilMittens=true;opponentLine="EVIL MITTENS AWAKENED. EYE LASERS AND ELEPHANT AMBUSH."}} })
    Screen.MODS->ModsScreen({pieceSet=it},{custom->customSkill=custom.skill;fen=custom.fen;mode=GameMode.BOT;screen=Screen.GAME;opponentLine="Custom mode loaded."},{screen=Screen.HOME})
   }
  }
 }
}

@Composable private fun HomeScreen(onPlay:()->Unit,onMods:()->Unit){
 Column(Modifier.fillMaxSize().padding(22.dp),verticalArrangement=Arrangement.SpaceBetween){
  Column(verticalArrangement=Arrangement.spacedBy(10.dp)){Row(verticalAlignment=Alignment.CenterVertically){Text("♞",color=accent,fontSize=42.sp);Spacer(Modifier.width(10.dp));Column{Text("LEVYCHESS",fontSize=27.sp,fontWeight=FontWeight.Black,letterSpacing=1.sp);Text("PLAY CHESS YOUR WAY",color=accent,fontSize=10.sp,letterSpacing=2.sp)}}
   Spacer(Modifier.height(20.dp));Text("Choose your next move.",fontSize=27.sp,fontWeight=FontWeight.Bold);Text("Play a personality bot or challenge someone beside you.",color=Color.LightGray,fontSize=14.sp)}
  Column(verticalArrangement=Arrangement.spacedBy(12.dp)){
   Card(Modifier.fillMaxWidth().clickable{onPlay()},colors=CardDefaults.cardColors(containerColor=Color(0xFF3B4D2B)),shape=RoundedCornerShape(20.dp)){Row(Modifier.padding(20.dp),verticalAlignment=Alignment.CenterVertically){Text("♟",fontSize=42.sp);Spacer(Modifier.width(18.dp));Column(Modifier.weight(1f)){Text("PLAY",fontSize=22.sp,fontWeight=FontWeight.Black);Text("Bots or two players on one phone",color=Color(0xFFE0E8D5),fontSize=12.sp)};Text("→",fontSize=28.sp)}}
   OutlinedButton(onClick=onMods,modifier=Modifier.fillMaxWidth().height(54.dp),shape=RoundedCornerShape(14.dp)){Text("MOD WORKSHOP",fontWeight=FontWeight.Bold)}
  }
  Text("LevyCHESS · Offline local play",color=Color.Gray,fontSize=11.sp)
 }
}
@Composable private fun ModeScreen(onBots:()->Unit,onLocal:()->Unit,onBack:()->Unit){
 Column(Modifier.fillMaxSize().padding(20.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){TextButton(onClick=onBack){Text("← BACK")};Text("Choose game mode",fontSize=27.sp,fontWeight=FontWeight.Bold);ModeCard("Play bots","Choose a chess personality, see their profile and chat intro.","♟",onBots);ModeCard("Pass & play","Two players. One phone. Take turns on the same board.","♙",onLocal)}
}
@Composable private fun ModeCard(title:String,subtitle:String,symbol:String,onClick:()->Unit){
 Card(Modifier.fillMaxWidth().clickable{onClick()},colors=CardDefaults.cardColors(containerColor=surfaceDark),shape=RoundedCornerShape(18.dp)){Row(Modifier.padding(20.dp),verticalAlignment=Alignment.CenterVertically){Text(symbol,fontSize=38.sp,color=accent);Spacer(Modifier.width(16.dp));Column(Modifier.weight(1f)){Text(title,fontWeight=FontWeight.Bold,fontSize=19.sp);Text(subtitle,color=Color.LightGray,fontSize=12.sp)};Text("›",fontSize=30.sp,color=accent)}}
}
@Composable private fun BotSelectScreen(selected:Bot,chipElo:Float,onChipElo:(Float)->Unit,onSelect:(Bot)->Unit,onStart:()->Unit,onBack:()->Unit){
 Column(Modifier.fillMaxSize().padding(horizontal=16.dp)){TextButton(onClick=onBack){Text("← BACK")};Text("Choose your opponent",fontSize=25.sp,fontWeight=FontWeight.Bold);Text("Tap a player to open their profile and pre-game chat.",color=Color.LightGray,fontSize=12.sp)
  LazyColumn(Modifier.weight(1f),contentPadding=PaddingValues(vertical=12.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){items(bots){bot->val active=selected.name==bot.name
   Card(Modifier.fillMaxWidth().clickable{onSelect(bot)},colors=CardDefaults.cardColors(containerColor=if(active)Color(0xFF39472E)else surfaceDark),shape=RoundedCornerShape(16.dp)){
    Row(Modifier.padding(12.dp),verticalAlignment=Alignment.CenterVertically){PlayerAvatar(bot.photo,bot.name,Modifier.size(66.dp));Spacer(Modifier.width(12.dp));Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){Text(bot.name,fontSize=17.sp,fontWeight=FontWeight.Bold);Text(bot.title,fontSize=11.sp,color=Color.LightGray);Text(bot.style,fontSize=10.sp,color=accent)};Text(if(bot.name=="CHIP")chipElo.toInt().toString()+" Elo" else bot.elo,color=accent,fontSize=11.sp,fontWeight=FontWeight.Bold)}
    if(active){Divider(color=Color(0xFF536147));Column(Modifier.padding(12.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){Text("CHAT WITH "+bot.name.uppercase(),color=accent,fontSize=10.sp,fontWeight=FontWeight.Bold);Text("“"+bot.intro+"”",fontSize=13.sp);if(bot.name=="CHIP"){Text("Strength · "+chipElo.toInt()+" Elo",color=accent,fontSize=12.sp);Slider(value=chipElo,onValueChange=onChipElo,valueRange=100f..3000f)};Button(onClick=onStart,modifier=Modifier.fillMaxWidth()){Text("PLAY "+bot.name.uppercase())}}}
   }
  }}
 }
}
@Composable private fun PlayerAvatar(url:String?,name:String,modifier:Modifier=Modifier){
 Box(modifier.clip(CircleShape).background(Color(0xFF424943)),contentAlignment=Alignment.Center){if(url!=null)AsyncImage(model=url,contentDescription="$name portrait",modifier=Modifier.fillMaxSize(),contentScale=ContentScale.Crop)else Text(name.take(1).uppercase(),fontSize=27.sp,fontWeight=FontWeight.Black,color=accent)}
}
@Composable private fun GameScreen(board:Board,legalMoves:List<com.github.bhlangonijr.chesslib.move.Move>,picked:String?,onPicked:(String?)->Unit,onMove:(com.github.bhlangonijr.chesslib.move.Move)->Unit,bot:Bot,mode:GameMode,whiteBottom:Boolean,onFlip:()->Unit,status:String,opponentLine:String,lastMoveLabel:String,pieceSet:PieceSet,gameOver:Boolean,onBack:()->Unit,onNew:()->Unit,showChat:Boolean,onToggleChat:()->Unit,evilLevy:Boolean,evilMittens:Boolean,onSecretTap:()->Unit){
 Column(Modifier.fillMaxSize().padding(horizontal=10.dp,vertical=6.dp),verticalArrangement=Arrangement.spacedBy(7.dp)){
  Row(verticalAlignment=Alignment.CenterVertically){TextButton(onClick=onBack){Text("← EXIT")};Spacer(Modifier.weight(1f));Text(if(mode==GameMode.LOCAL)"PASS & PLAY" else "VS "+bot.name.uppercase(),color=accent,fontWeight=FontWeight.Bold,fontSize=12.sp);Spacer(Modifier.weight(1f));TextButton(onClick=onToggleChat){Text(if(showChat)"HIDE CHAT" else "CHAT")}}
  Row(verticalAlignment=Alignment.CenterVertically,horizontalArrangement=Arrangement.spacedBy(10.dp)){Box(Modifier.clickable{onSecretTap()}){PlayerAvatar(if(mode==GameMode.BOT&&evilLevy&&bot.name=="Levy")"file:///android_asset/avatars/levy_secret.webp" else if(mode==GameMode.BOT&&evilMittens&&bot.name=="Mittens")"file:///android_asset/avatars/mittens_secret.webp" else if(mode==GameMode.BOT)bot.photo else null,if(evilLevy&&bot.name=="Levy")"Evil Levy" else bot.name,Modifier.size(46.dp))};Column(Modifier.weight(1f)){Text(if(mode==GameMode.BOT)bot.name else "Opponent",fontWeight=FontWeight.Bold);Text(if(mode==GameMode.BOT)bot.elo+" · "+bot.title else "Local two-player game",color=Color.LightGray,fontSize=10.sp)};Text("● READY",color=Color(0xFF9BCB75),fontSize=9.sp)}
  if((evilLevy&&bot.name=="Levy"||evilMittens&&bot.name=="Mittens")&&mode==GameMode.BOT){ Text(if(bot.name=="Levy")"☠ EVIL LEVY AWAKENED" else "☠ EVIL MITTENS AWAKENED",color=Color(0xFFFF5252),fontWeight=FontWeight.Black,fontSize=13.sp); EvilEffects(bot.name) }
  if(showChat)Card(colors=CardDefaults.cardColors(containerColor=surfaceDark),shape=RoundedCornerShape(12.dp)){Row(Modifier.padding(10.dp),verticalAlignment=Alignment.CenterVertically){PlayerAvatar(if(mode==GameMode.BOT)bot.photo else null,bot.name,Modifier.size(34.dp));Spacer(Modifier.width(9.dp));Column{Text(if(mode==GameMode.BOT)bot.name else "Game table",color=accent,fontWeight=FontWeight.Bold,fontSize=11.sp);Text(opponentLine,fontSize=12.sp)}}}
  Row(Modifier.fillMaxWidth(),verticalAlignment=Alignment.CenterVertically){Text(if(board.sideToMove.toString()=="WHITE")"White to move" else "Black to move",fontWeight=FontWeight.Bold,fontSize=13.sp);Spacer(Modifier.weight(1f));Text(status,color=Color.LightGray,fontSize=10.sp,maxLines=1)}
  Column(Modifier.fillMaxWidth().aspectRatio(1f),verticalArrangement=Arrangement.spacedBy(1.dp)){for(displayRow in 0..7){val row=if(whiteBottom)7-displayRow else displayRow;Row(Modifier.weight(1f),horizontalArrangement=Arrangement.spacedBy(1.dp)){for(displayCol in 0..7){val col=if(whiteBottom)displayCol else 7-displayCol;val squareName=""+('a'+col)+(row+1);val square=Square.valueOf(squareName.uppercase());val piece=board.getPiece(square);val selected=picked==squareName;val target=picked!=null&&legalMoves.any{it.from.toString().lowercase()==picked&&it.to.toString().lowercase()==squareName};val whitePiece=piece!=Piece.NONE&&piece.fenSymbol.toString().first().isUpperCase();val glyph=if(piece==Piece.NONE)"" else if(pieceSet.enabled)pieceSet.symbol(piece)else piece.fanSymbol
   Box(Modifier.weight(1f).fillMaxHeight().background(when{selected->Color(0xFFF6F669);target->Color(0xFFB8CC73);(row+col)%2==0->wood;else->green}).clickable{if(gameOver)return@clickable;if(picked==null){if(piece!=Piece.NONE&&(board.sideToMove.toString()=="WHITE")==whitePiece)onPicked(squareName)}else{val move=legalMoves.firstOrNull{it.from.toString().lowercase()==picked&&it.to.toString().lowercase()==squareName&&(it.promotion==Piece.WHITE_QUEEN||it.promotion==Piece.BLACK_QUEEN||it.promotion==Piece.NONE)};if(move!=null)onMove(move)else if(piece!=Piece.NONE&&(board.sideToMove.toString()=="WHITE")==whitePiece)onPicked(squareName)else onPicked(null)}},contentAlignment=Alignment.Center){if(target&&piece==Piece.NONE)Box(Modifier.size(9.dp).clip(CircleShape).background(Color(0x66333333)));Text(glyph,fontFamily=FontFamily.Serif,fontSize=31.sp,color=if(whitePiece)Color(0xFFFFFEF5)else Color(0xFF202020),fontWeight=FontWeight.Bold)}
  }}}}
  if(lastMoveLabel.isNotBlank())Text(lastMoveLabel,color=accent,fontWeight=FontWeight.Bold,fontSize=11.sp)
  Row(horizontalArrangement=Arrangement.spacedBy(8.dp)){OutlinedButton(onClick=onFlip,modifier=Modifier.weight(1f)){Text("FLIP BOARD")};Button(onClick=onNew,modifier=Modifier.weight(1f)){Text("NEW GAME")}}
  if(gameOver)Text(if(board.isMated)"CHECKMATE" else "DRAW",color=accent,fontWeight=FontWeight.Black,fontSize=18.sp)
 }
}
@Composable private fun ModsScreen(onPieceSetChanged:(PieceSet)->Unit,onStartMode:(CustomMode)->Unit,onBack:()->Unit){
 Column(Modifier.fillMaxSize().padding(16.dp)){TextButton(onClick=onBack){Text("← BACK")};Text("Mod workshop",fontSize=24.sp,fontWeight=FontWeight.Bold);ModStudio(onPieceSetChanged=onPieceSetChanged,onStartMode=onStartMode)}
}


@Composable private fun EvilEffects(name:String){
 val transition=rememberInfiniteTransition(label="evil-effects")
 val pulse by transition.animateFloat(initialValue=0.4f,targetValue=1f,animationSpec=infiniteRepeatable(tween(420),RepeatMode.Reverse),label="laser-pulse")
 val drift by transition.animateFloat(initialValue=0f,targetValue=1f,animationSpec=infiniteRepeatable(tween(1300,easing=LinearEasing),RepeatMode.Reverse),label="elephant-drift")
 Column(Modifier.fillMaxWidth().padding(vertical=2.dp),verticalArrangement=Arrangement.spacedBy(3.dp)){
  Canvas(Modifier.fillMaxWidth().height(34.dp)){
   val beam=Color(0xFFFF1010).copy(alpha=pulse)
   val left=androidx.compose.ui.geometry.Offset(2f,size.height*0.28f)
   val right=androidx.compose.ui.geometry.Offset(2f,size.height*0.72f)
   val far1=androidx.compose.ui.geometry.Offset(size.width-2f,size.height*0.36f)
   val far2=androidx.compose.ui.geometry.Offset(size.width-2f,size.height*0.64f)
   drawLine(beam,left,far1,strokeWidth=8f,cap=StrokeCap.Round)
   drawLine(Color.White.copy(alpha=pulse),left,far1,strokeWidth=2f,cap=StrokeCap.Round)
   drawLine(beam,right,far2,strokeWidth=8f,cap=StrokeCap.Round)
   drawLine(Color.White.copy(alpha=pulse),right,far2,strokeWidth=2f,cap=StrokeCap.Round)
  }
  Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.SpaceBetween){
   Text("🐘",fontSize=30.sp,modifier=Modifier.offset(x=(drift*28).dp))
   Text("🐘",fontSize=35.sp,modifier=Modifier.offset(x=(-drift*24).dp))
   Text("🐘",fontSize=27.sp,modifier=Modifier.offset(x=(drift*15).dp))
  }
  Text(if(name=="Levy")"EYE LASERS · ELEPHANTS FROM THE VOID" else "MITTENS' EYE LASERS · ELEPHANT AMBUSH",color=Color(0xFFFF6969),fontSize=9.sp,fontWeight=FontWeight.Black)
 }
}
