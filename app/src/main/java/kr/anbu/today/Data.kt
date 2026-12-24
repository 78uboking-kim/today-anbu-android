package kr.anbu.today

data class Step(val title: String, val body: String)

data class Lesson(
    val id: String,
    val name: String,
    val steps: List<Step>,
    val hasPractice: Boolean = false,
)

val LESSONS = listOf(
    Lesson(
        id = "kiosk",
        name = "카페 키오스크로 주문하기",
        hasPractice = true,
        steps = listOf(
            Step("화면을 눌러 시작해요", "\"주문하려면 터치하세요\" 같은 글이 보이면 화면을 한 번 눌러요. 세게 누르지 않아도 돼요."),
            Step("먹고 갈지 가져갈지 골라요", "\"매장\" 또는 \"포장\" 중 하나를 눌러요. 헷갈리면 \"매장\"을 누르면 돼요."),
            Step("메뉴를 눌러요", "먹고 싶은 메뉴를 한 번만 눌러요. 담기면 화면 아래 장바구니에 나타나요."),
            Step("결제하기를 눌러요", "\"결제하기\"를 누르고 안내에 따라 카드를 끝까지 꽂아요. 영수증은 안 받아도 돼요."),
            Step("번호가 불리면 받아요", "화면이나 영수증에 주문 번호가 나와요. 그 번호가 불리면 받으러 가요."),
        ),
    ),
    Lesson(
        id = "hospital",
        name = "병원 접수 키오스크 쓰기",
        steps = listOf(
            Step("\"접수\"를 눌러요", "화면 첫 줄에 있는 \"접수\" 또는 \"진료 접수\" 버튼을 눌러요."),
            Step("진료과를 골라요", "오늘 가는 진료과(내과, 정형외과 등)를 눌러요. 모르겠으면 안내 직원에게 물어봐요."),
            Step("신분증을 확인해요", "신분증이나 건강보험증을 화면이 안내하는 곳에 대요. 화면 모양은 병원마다 달라요."),
            Step("접수증을 받아요", "접수증이 나오면 대기 번호를 확인하고 앉아서 기다려요."),
        ),
    ),
    Lesson(
        id = "ai",
        name = "AI에게 물어보기",
        steps = listOf(
            Step("말하거나 써서 물어봐요", "AI는 사람에게 말하듯 물어보면 돼요. 예를 들어 \"오늘 날씨 어때?\"라고 해 보세요."),
            Step("어려우면 쉽게 말해 달라고 해요", "답이 어려우면 \"쉽게 말해줘\"라고 하면 다시 쉬운 말로 알려줘요."),
            Step("약, 돈, 건강은 한 번 더 확인해요", "AI가 틀릴 때도 있어요. 약이나 돈, 건강에 대한 답은 가족이나 의사, 약사에게 꼭 확인해요."),
            Step("수상한 문자는 링크를 누르지 않아요", "모르는 사람이 보낸 문자의 링크는 누르지 않아요. 내용을 AI나 가족에게 먼저 보여주고 물어봐요."),
        ),
    ),
)

/** 전화를 걸 수 있는 연락처 이름. 번호는 사용자가 연락처 탭에서 직접 넣는다. */
val CONTACT_NAMES = listOf("큰아들", "딸", "동네 병원")

sealed interface Action {
    data class Call(val name: String) : Action
    data class OpenLesson(val id: String) : Action
    data object AskWho : Action
    data object Sos : Action
    data object None : Action
}

data class Reply(val text: String, val action: Action = Action.None)

/**
 * 0.1 버전의 도우미는 키워드로 의도를 고른다.
 * 서버가 준비되면 [interpret]를 AI 모델 호출로 바꾼다.
 */
fun interpret(input: String): Reply {
    val t = input.trim()
    return when {
        Regex("전화|연락").containsMatchIn(t) -> {
            val name = when {
                Regex("큰아들|첫째|아들").containsMatchIn(t) -> "큰아들"
                Regex("딸|둘째").containsMatchIn(t) -> "딸"
                Regex("병원").containsMatchIn(t) -> "동네 병원"
                else -> null
            }
            if (name != null) Reply("${name}에게 전화를 걸까요?", Action.Call(name))
            else Reply("누구에게 전화할까요?", Action.AskWho)
        }
        Regex("아파|도와|살려|쓰러").containsMatchIn(t) ->
            Reply("많이 불편하세요? 바로 전화를 걸 수 있게 해 드릴게요.", Action.Sos)
        Regex("접수").containsMatchIn(t) ->
            Reply("병원 접수 키오스크를 같이 해 봐요.", Action.OpenLesson("hospital"))
        Regex("키오스크|주문|무인").containsMatchIn(t) ->
            Reply("키오스크 주문하는 법을 같이 해 봐요.", Action.OpenLesson("kiosk"))
        Regex("ai|인공지능|에이아이|챗", RegexOption.IGNORE_CASE).containsMatchIn(t) ->
            Reply("AI에게 물어보는 법을 같이 해 봐요.", Action.OpenLesson("ai"))
        else ->
            Reply("아직 배우는 중이에요. \"큰아들에게 전화해줘\", \"키오스크 알려줘\"처럼 말씀해 보세요.")
    }
}
