package kr.anbu.today

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.speech.RecognizerIntent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private const val TAB_CHECKIN = 0
private const val TAB_HELPER = 1
private const val TAB_CONTACTS = 2

@Composable
fun AppRoot(store: Store) {
    var tab by rememberSaveable { mutableIntStateOf(TAB_CHECKIN) }
    val appContext = LocalContext.current.applicationContext
    val speaker = remember { Speaker(appContext) }
    DisposableEffect(Unit) { onDispose { speaker.shutdown() } }
    LaunchedEffect(tab) { speaker.stop() }
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        bottomBar = {
            NavigationBar {
                NavigationBarItem(
                    selected = tab == TAB_CHECKIN,
                    onClick = { tab = TAB_CHECKIN },
                    icon = { Icon(Icons.Filled.Home, contentDescription = null) },
                    label = { Text("안부") },
                )
                NavigationBarItem(
                    selected = tab == TAB_HELPER,
                    onClick = { tab = TAB_HELPER },
                    icon = { Icon(Icons.Filled.Star, contentDescription = null) },
                    label = { Text("AI 도우미") },
                )
                NavigationBarItem(
                    selected = tab == TAB_CONTACTS,
                    onClick = { tab = TAB_CONTACTS },
                    icon = { Icon(Icons.Filled.Person, contentDescription = null) },
                    label = { Text("연락처") },
                )
            }
        },
    ) { padding ->
        Column(
            Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            when (tab) {
                TAB_CHECKIN -> CheckInScreen(store)
                TAB_HELPER -> HelperScreen(store, speaker)
                else -> ContactsScreen(store)
            }
        }
    }
}

/** 전화 앱을 번호가 채워진 상태로 연다. 실제 발신은 사용자가 통화 버튼을 눌러야 한다. */
fun openDialer(context: Context, number: String) {
    try {
        context.startActivity(Intent(Intent.ACTION_DIAL, Uri.parse("tel:$number")))
    } catch (_: ActivityNotFoundException) {
        // 전화 앱이 없는 기기에서는 아무것도 하지 않는다.
    }
}

// ───────── 안부 ─────────

@Composable
private fun CheckInScreen(store: Store) {
    Text(
        if (store.checkedToday) "오늘도 확인했어요" else "좋은 하루예요",
        fontSize = 28.sp,
        fontWeight = FontWeight.Black,
    )
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Button(
            onClick = { if (!store.checkedToday) store.checkIn() },
            enabled = !store.checkedToday,
            shape = CircleShape,
            modifier = Modifier.size(224.dp),
            colors = ButtonDefaults.buttonColors(
                disabledContainerColor = MaterialTheme.colorScheme.primaryContainer,
                disabledContentColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
        ) {
            Text(
                if (store.checkedToday) "${store.checkedTime}\n확인 완료" else "오늘도\n괜찮아요",
                fontSize = 26.sp,
                fontWeight = FontWeight.Black,
                textAlign = TextAlign.Center,
            )
        }
    }
    if (store.checkedToday) {
        Text("오늘 몸은 어떠세요?", fontWeight = FontWeight.Bold, fontSize = 18.sp)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("good" to "좋아요", "soso" to "그저 그래요", "sick" to "아파요").forEach { (key, label) ->
                FilterChip(
                    selected = store.moodToday == key,
                    onClick = { store.setMood(key) },
                    label = { Text(label, fontSize = 16.sp) },
                )
            }
        }
    }
    FilterChip(
        selected = store.medsToday,
        onClick = { store.toggleMeds() },
        label = { Text("약 먹었어요", fontSize = 16.sp) },
    )
    Text(
        "0.1 버전은 이 폰 안에만 기록해요. 가족에게 알리는 기능은 다음 버전에서 서버와 함께 들어가요.",
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 14.sp,
    )
}

// ───────── AI 도우미 ─────────

private data class Line(val mine: Boolean, val text: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HelperScreen(store: Store, speaker: Speaker) {
    val context = LocalContext.current
    var lessonId by rememberSaveable { mutableStateOf<String?>(null) }
    val current = LESSONS.firstOrNull { it.id == lessonId }
    if (current != null) {
        LessonScreen(
            lesson = current,
            store = store,
            speaker = speaker,
            onBack = { lessonId = null },
            onFinish = {
                store.finishLesson(current.id)
                lessonId = null
            },
        )
        return
    }

    val chat = remember { mutableStateListOf<Line>() }
    var pending by remember { mutableStateOf<Action>(Action.None) }
    var input by rememberSaveable { mutableStateOf("") }

    fun say(text: String) {
        chat.add(Line(false, text))
        if (store.voiceOut) speaker.speak(text)
    }

    fun ask(text: String) {
        if (text.isBlank()) return
        chat.add(Line(true, text.trim()))
        val reply = interpret(text)
        say(reply.text)
        if (reply.action is Action.OpenLesson) {
            lessonId = reply.action.id
            pending = Action.None
        } else {
            pending = reply.action
        }
        input = ""
    }

    // 폰의 기본 음성 인식 화면을 띄우고, 인식된 문장을 글로 입력한 것처럼 처리한다.
    val speechLauncher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val heard = result.data
                ?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull()
            if (!heard.isNullOrBlank()) ask(heard)
        }
    }

    fun listen() {
        speaker.stop()
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, "ko-KR")
            putExtra(RecognizerIntent.EXTRA_PROMPT, "말씀해 주세요")
        }
        try {
            speechLauncher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            say("이 폰에서는 음성 입력을 쓸 수 없어요. 글로 써 주세요.")
        }
    }

    fun call(name: String) {
        val number = store.phone(name)
        pending = Action.None
        if (number.isBlank()) {
            say("${name} 번호가 아직 없어요. 아래 연락처 탭에서 번호를 먼저 넣어 주세요.")
        } else {
            say("전화 화면을 열었어요. 초록색 통화 버튼을 눌러 주세요.")
            openDialer(context, number)
        }
    }

    Text("무엇을 도와드릴까요?", fontSize = 26.sp, fontWeight = FontWeight.Black)
    Button(
        onClick = { listen() },
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp),
    ) {
        Text("말로 하기", fontSize = 22.sp, fontWeight = FontWeight.Black)
    }
    FilterChip(
        selected = store.voiceOut,
        onClick = {
            val on = !store.voiceOut
            store.updateVoiceOut(on)
            if (!on) speaker.stop()
        },
        label = { Text("답을 소리로 읽어 주기", fontSize = 16.sp) },
    )
    if (store.voiceOut && speaker.unavailable) {
        Text(
            "이 폰에는 한국어 음성이 없어서 읽어 줄 수 없어요. 폰 설정의 음성 출력에서 한국어 음성 데이터를 설치해 주세요.",
            color = MaterialTheme.colorScheme.error,
            fontSize = 14.sp,
        )
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = input,
            onValueChange = { input = it },
            modifier = Modifier.weight(1f),
            placeholder = { Text("예: 큰아들에게 전화해줘") },
            singleLine = true,
        )
        Button(onClick = { ask(input) }) { Text("보내기") }
    }
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("큰아들에게 전화해줘", "키오스크 알려줘").forEach { q ->
            FilterChip(selected = false, onClick = { ask(q) }, label = { Text(q) })
        }
    }
    chat.takeLast(6).forEach { line ->
        Row(
            Modifier.fillMaxWidth(),
            horizontalArrangement = if (line.mine) Arrangement.End else Arrangement.Start,
        ) {
            Card(
                modifier = Modifier.widthIn(max = 320.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (line.mine) MaterialTheme.colorScheme.surface
                    else MaterialTheme.colorScheme.primaryContainer,
                ),
            ) {
                Text(line.text, Modifier.padding(14.dp), fontSize = 18.sp)
            }
        }
    }
    when (val p = pending) {
        is Action.Call -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(onClick = { call(p.name) }) { Text("전화 걸기") }
            OutlinedButton(onClick = { pending = Action.None }) { Text("아니요") }
        }
        Action.AskWho -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            CONTACT_NAMES.forEach { n ->
                FilterChip(selected = false, onClick = { call(n) }, label = { Text(n) })
            }
        }
        Action.Sos -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Button(
                onClick = { openDialer(context, "119"); pending = Action.None },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
            ) { Text("119 전화 화면 열기") }
            OutlinedButton(onClick = { call("큰아들") }) { Text("큰아들") }
        }
        else -> Unit
    }

    Text("배워 보기", fontWeight = FontWeight.Bold, fontSize = 18.sp)
    LESSONS.forEach { l ->
        Card(onClick = { lessonId = l.id }, modifier = Modifier.fillMaxWidth()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(Modifier.weight(1f)) {
                    Text(l.name, fontWeight = FontWeight.Bold, fontSize = 17.sp)
                    Text(
                        "${l.steps.size}단계" + if (l.hasPractice) " + 연습" else "",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Text(
                    if (l.id in store.lessonsDone) "완료" else "시작",
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
    Text(
        "0.1 버전의 도우미는 정해 둔 말에만 답해요. AI 모델 연결은 서버와 함께 다음 버전에서 넣어요.",
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 14.sp,
    )
}

@Composable
private fun LessonScreen(
    lesson: Lesson,
    store: Store,
    speaker: Speaker,
    onBack: () -> Unit,
    onFinish: () -> Unit,
) {
    var step by rememberSaveable(lesson.id) { mutableIntStateOf(0) }
    val total = lesson.steps.size
    LaunchedEffect(step) {
        val s = lesson.steps.getOrNull(step)
        if (s != null && store.voiceOut) speaker.speak("${step + 1}. ${s.title}. ${s.body}")
    }
    TextButton(onClick = onBack) { Text("← 목록으로") }
    Text(lesson.name, color = MaterialTheme.colorScheme.onSurfaceVariant)

    if (step < total) {
        val s = lesson.steps[step]
        Text("${step + 1}. ${s.title}", fontSize = 26.sp, fontWeight = FontWeight.Black)
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer),
        ) {
            Text(s.body, Modifier.padding(18.dp), fontSize = 21.sp, lineHeight = 32.sp)
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (step > 0) OutlinedButton(onClick = { step -= 1 }) { Text("이전") }
            OutlinedButton(onClick = { speaker.speak("${step + 1}. ${s.title}. ${s.body}") }) { Text("다시 듣기") }
            Button(onClick = {
                if (step == total - 1 && !lesson.hasPractice) onFinish() else step += 1
            }) {
                Text(
                    when {
                        step < total - 1 -> "다음"
                        lesson.hasPractice -> "연습해 보기"
                        else -> "다 배웠어요"
                    },
                )
            }
        }
    } else {
        KioskPractice(onFinish)
    }
}

/** 카페 키오스크를 흉내 낸 연습 화면. 돈이 나가지 않는다. */
@Composable
private fun KioskPractice(onFinish: () -> Unit) {
    var stage by rememberSaveable { mutableIntStateOf(0) }
    var mode by rememberSaveable { mutableStateOf("") }
    var pick by rememberSaveable { mutableStateOf("") }

    Text("연습해 보기", fontSize = 26.sp, fontWeight = FontWeight.Black)
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            when (stage) {
                0 -> {
                    Text("먹고 갈까요, 가져갈까요?", fontWeight = FontWeight.Black, fontSize = 20.sp)
                    OutlinedButton(onClick = { mode = "매장"; stage = 1 }, modifier = Modifier.fillMaxWidth()) {
                        Text("매장에서 먹기", fontSize = 18.sp)
                    }
                    OutlinedButton(onClick = { mode = "포장"; stage = 1 }, modifier = Modifier.fillMaxWidth()) {
                        Text("포장하기", fontSize = 18.sp)
                    }
                }
                1 -> {
                    Text("메뉴를 눌러 주세요", fontWeight = FontWeight.Black, fontSize = 20.sp)
                    listOf("아메리카노" to "3,000원", "카페라떼" to "3,500원", "녹차" to "3,500원").forEach { (n, price) ->
                        OutlinedButton(onClick = { pick = n; stage = 2 }, modifier = Modifier.fillMaxWidth()) {
                            Text("$n  $price", fontSize = 18.sp)
                        }
                    }
                }
                2 -> {
                    Text("장바구니", fontWeight = FontWeight.Black, fontSize = 20.sp)
                    Text("$mode · $pick 1잔", fontSize = 20.sp, fontWeight = FontWeight.Bold)
                    Button(onClick = { stage = 3 }, modifier = Modifier.fillMaxWidth()) {
                        Text("결제하기", fontSize = 18.sp)
                    }
                }
                else -> {
                    Text("주문이 끝났어요", fontWeight = FontWeight.Black, fontSize = 20.sp)
                    Text("주문 번호 27번", fontSize = 22.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
    if (stage < 3) {
        Text("연습이라 돈은 나가지 않아요.", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
    } else {
        Button(onClick = onFinish) { Text("배우기 마치기") }
    }
}

// ───────── 연락처 ─────────

@Composable
private fun ContactsScreen(store: Store) {
    Text("연락처", fontSize = 26.sp, fontWeight = FontWeight.Black)
    Text(
        "도우미가 전화를 걸어 줄 번호예요. 번호는 이 폰 안에만 저장돼요.",
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    CONTACT_NAMES.forEach { name ->
        var value by remember(name) { mutableStateOf(store.phone(name)) }
        OutlinedTextField(
            value = value,
            onValueChange = {
                value = it
                store.setPhone(name, it)
            },
            label = { Text(name) },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
        )
    }
}
