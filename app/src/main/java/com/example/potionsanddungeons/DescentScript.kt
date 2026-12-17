package com.example.potionsanddungeons

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import kotlin.random.Random
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

internal fun tale(words: String, eye: Boolean = false) = StoryLine(StorySpeaker.NARRATOR, words, eye)
internal fun vivien(words: String) = StoryLine(StorySpeaker.VIVIEN, words)
internal fun felix(words: String) = StoryLine(StorySpeaker.FELIX, words)
internal fun walter(words: String) = StoryLine(StorySpeaker.WALTER, words)
private fun young(words: String) = StoryLine(StorySpeaker.YOUNG, words)
private fun edgar(words: String) = StoryLine(StorySpeaker.EDGAR, words)
private fun emil(words: String) = StoryLine(StorySpeaker.EMIL, words)
private fun konrad(words: String) = StoryLine(StorySpeaker.KONRAD, words)
private fun elias(words: String) = StoryLine(StorySpeaker.ELIAS, words)

internal val riverPrelude = listOf(
    tale("Таверна «Последний ночлег». До рассвета два часа. За мокрым стеклом, на другом берегу реки, темнеет заброшенная столица. Феликс рисует на запотевшем окне лошадь."),
    felix("Вот примерно такая. Только хвост подлиннее. Ты же помнишь, какой у нашей лошади был хвост?"),
    vivien("Почему «был»? Феликс, в прошлый раз после такой паузы мне пришлось принимать роды у козы, чтобы нас пустили на паром."),
    felix("И козочку назвали в твою честь. Ты потом неделю всем про неё рассказывала."),
    tale("На стол ложится мокрый кошель. Из-под него торчит край расписки за лошадь."),
    walter("Ваша кобыла у меня. Она лягается, если подходить справа. В следующий раз напишите об этом на бумажке."),
    felix("Вивьен, знакомься. Вальтер Крейн. Тот самый человек, благодаря которому к обеду я выкуплю нашу лошадь."),
    walter("Двести сейчас. Восемьсот получите здесь же, когда вернётесь. В лавке Элиаса Вейна остался флакон. Если верить этикетке, там бессмертие."),
    vivien("Вейн и правда его сварил? Мне хватит пары капель для анализа. Если я повторю рецепт, сколько людей можно будет вылечить…"),
    felix("И на каждой бутылке золотыми буквами «Вивьен». Ты ведь уже придумала этикетку?"),
    vivien("Серебряными. Господин Крейн, я сверила три плана города. Лавки Вейна нигде нет."),
    tale("Старик прижимает платок ко рту. Пока он разворачивает карту, на белом полотне медленно расползается красное пятно.")
)

@Composable
internal fun RuinedCapital(morning: Boolean) {
    Canvas(Modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        val unit = minOf(w / 820f,h / 500f)
        val water = h * .49f
        val xMoon = w * .62f
        val yMoon = h * .26f
        val light = if (morning) Color(0xFFFFBD91) else Color(0xFFFFD8B8)
        val sky = if (morning) Color(0xFFBC6761) else Color(0xFF69455D)
        drawRect(Brush.verticalGradient(listOf(Color(0xFF151325),sky,Color(0xFF302538),Color(0xFF100F19)),endY = water*2))
        drawCircle(Brush.radialGradient(listOf(light.copy(alpha=.58f),Color.Transparent),Offset(xMoon,yMoon),156*unit),156*unit,Offset(xMoon,yMoon))
        drawCircle(light,43*unit,Offset(xMoon,yMoon))
        val rng = Random(731)
        repeat(90) {
            drawCircle(light.copy(alpha = rng.nextFloat()*.68f),unit*(rng.nextFloat()+.3f),Offset(rng.nextFloat()*w,rng.nextFloat()*water))
        }
        for (layer in 0..2) {
            val stone = listOf(Color(0xFF684156),Color(0xFF432B40),Color(0xFF241C30))[layer]
            var x = -20*unit
            while (x < w) {
                val span = (13+rng.nextInt(34))*unit
                val top = water - (20 + (2-layer)*18 + rng.nextInt(34))*unit
                val peak = top - (9+rng.nextInt(22))*unit
                drawPath(Path().apply {
                    moveTo(x,water); lineTo(x,top); lineTo(x+span*.4f,peak)
                    lineTo(x+span*.55f,peak+9*unit); lineTo(x+span*.7f,peak+4*unit)
                    lineTo(x+span,top); lineTo(x+span,water); close()
                },stone)
                x += span
            }
            if (layer == 1) for (i in 0..4) {
                val tower = w*listOf(.17f,.35f,.43f,.51f,.79f)[i]
                val top = water - listOf(120,149,180,125,143)[i]*unit
                val half = (if (i==2) 23 else 13)*unit
                drawRect(stone,Offset(tower-half,top),Size(2*half,water-top))
                for (j in -1..1) drawRect(stone,Offset(tower+half*j*.73f-half*.23f,top-(8+j*3)*unit),
                    Size(half*.46f,18*unit))
                drawRect(Color(0xFF251B2C),Offset(tower-3*unit,top+14*unit),Size(6*unit,22*unit))
                if (i==2) drawPath(Path().apply {
                    moveTo(tower-half,top);lineTo(tower+3*unit,top-32*unit)
                    lineTo(tower+2*unit,top-13*unit);lineTo(tower+half,top);close()
                },stone)
            }
        }
        repeat(110) {
            val f = rng.nextFloat()
            val x = xMoon + (rng.nextFloat()-.5f)*unit*(62+150*f)
            val y = water+f*h*.35f
            drawLine(light.copy(alpha=.42f*(1-f)),Offset(x,y),Offset(x+unit*(4+rng.nextInt(40)),y),2*unit)
        }
        drawRect(Brush.verticalGradient(listOf(Color.Transparent,Color(0xFF110B17)),startY=water))
    }
}

@Composable
internal fun DescentPrelude(explore: Boolean = false, done: (Boolean) -> Unit) {
    var index by remember { mutableIntStateOf(0) }
    var map by remember { mutableStateOf(false) }
    var coins by remember { mutableStateOf(false) }
    var tag by remember { mutableStateOf(false) }
    var atTable by remember { mutableStateOf(!explore) }
    if (index == riverPrelude.size && !atTable) {
        TavernWalk(onTable = { atTable = true }, onAccept = { index++ }) { spot ->
            when (spot) {
                InnSpot.MAP -> map = true
                InnSpot.PURSE -> coins = true
                InnSpot.TAG -> tag = true
                else -> Unit
            }
        }
        return
    }
    val after = listOf(
        walter(if (map) "На плане она числится как кирпичная стена. Я сам заплатил землемеру." else "Лавку я вам покажу. С дороги надо свернуть у старой красильни."),
        felix(if (coins) "Монеты ещё королевские. За такие мне дадут двух лошадей. Так сколько нас идёт?" else "Сколько нас идёт? За мостом поодиночке даже разбойники не ходят."),
        walter("Трое. Вы двое и я."),
        felix("А я рассчитывал на четвёртого. Хоть кто-то постоял бы на стрёме."),
        walter("Четверых там однажды уже было достаточно.")
    )
    Box(Modifier.fillMaxSize().background(Color(0xFF130F19))) {
        RuinedCapital(index > riverPrelude.size)
        if (index < riverPrelude.size) {
            CampaignDialogue(riverPrelude[index]) { index++ }
        } else if (index == riverPrelude.size) {
            Column(Modifier.align(Alignment.Center).widthIn(max = 540.dp).fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 54.dp).background(Color(0xED201724))
                .verticalScroll(rememberScrollState()).padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                Text("На столе у окна", fontSize = 27.sp, color = AppColors.accent)
                PotionOutlinedButton(onClick = { map = true }, enabled = !map) { Text("Развернуть карту") }
                if (map) Text("Вместо номера дома нарисована глухая стена. Бумага протёрта насквозь на сгибе вдоль переулка.")
                PotionOutlinedButton(onClick = { coins = true }, enabled = !coins) { Text("Проверить золото") }
                if (coins) Text("Феликс узнаёт королевскую чеканку. Такой монетой можно откупиться от дозорного на мосту.")
                PotionOutlinedButton(onClick = { tag = true }, enabled = !tag) { Text("Перевернуть конюшенную бирку") }
                if (tag) Text("До моста заказаны три лошади. Обратно — только две. Вальтер прячет бирку. «Я медленно езжу. Не хочу вас задерживать».")
                if (explore) PotionOutlinedButton(onClick = { atTable = false }) { Text("Осмотреть таверну") }
                PotionButton(onClick = { index++ },modifier = Modifier.fillMaxWidth()) { Text("Принять заказ") }
            }
        } else {
            val beat = index - riverPrelude.size - 1
            CampaignDialogue(after[beat]) { if (beat == after.lastIndex) done(coins) else index++ }
        }
        Row(Modifier.align(Alignment.TopCenter).widthIn(max = 1040.dp).fillMaxWidth().padding(horizontal = 16.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Text("Пролог · Последний ночлег", Modifier.weight(1f), color = AppColors.accent)
            PotionTextButton(onClick = { if (index < riverPrelude.size) { atTable = true; index = riverPrelude.size } else done(coins) }) { Text(if (index < riverPrelude.size) "К столу" else "К мосту") }
        }
    }
}

internal fun Descent.chapterOpening() = when (stage) {
    0 -> FirstDescentStory.opening
    1 -> listOf(
        felix("Снаружи крапива мне по пояс. А здесь кто-то намёл сор в кучку. Видишь? Даже совок ещё стоит."),
        vivien("Поставь фонарь на пол. Медленно. У тебя над головой…"),
        tale("Между балками открывается огромный глаз. Феликс пригибается. Зрачок опускается вслед за ним.", true),
        felix("Вивьен, у меня пальцы свело. Сними фонарь с руки, пожалуйста."),
        vivien("Держу. Дыши. Только не беги, я тебя прошу."),
        tale("Глаз провожает их взглядом. Под прилавком всхрапывает что-то большое.")
    )
    2 -> listOf(
        if (choices[1] == '0') vivien("Под стеклом до сих пор тепло. У нас в академии на обогрев такого сада уходила половина леса.")
        else felix("Канал сухой. Удобно, если не считать тех, кто висит в корнях прямо над нами."),
        walter("У дальнего дерева висит красный рюкзак. Посмотрите, цел ли ремень."),
        felix("Из всех вещей, которые меня здесь беспокоят, ремень идёт где-то сразу за судьбой моей лошади."),
        walter("Я этот ремень починил перед их выходом. Три недели назад.")
    )
    3 -> listOf(
        vivien("У троих одна и та же расписка. А под печатью бумага тонкая, будто с неё соскоблили подпись."),
        felix("Не надо её проявлять. Я могу сказать тебе, что там написано. У меня такая же."),
        vivien("И ты всю дорогу слушал, как я делю с тобой деньги за рецепт?"),
        felix("Я собирался рассказать, как только мы выйдем. На улице мне было бы проще от тебя убежать.")
    )
    4 -> listOf(
        tale("Над рабочим столом висит портрет женщины. К раме приколота записка."),
        vivien("«Её звали Марта. Вы прожили вместе двадцать три года. Она умерла весной. Ты очень её любил»."),
        felix("Зачем писать такое самому себе?"),
        vivien("У отца под конец на каждой двери была бумажка. Кухня. Спальня. Однажды он спросил, как подписать меня."),
        walter("Он вас потом хоть раз узнал?"),
        vivien("Раз. Я до сих пор помню, что на мне тогда было.")
    )
    5 -> listOf(
        tale("Тридцать семь лет назад. Из распахнутых окон льётся музыка. На полу лавки четверо делят одну пару войлочных бахил."),
        konrad("Кто нанимал меня открыть замок, тот пусть и снимает сапоги. Мне потом по крышам лезть."),
        emil("Тише, Конрад! Вейн спит наверху. Если услышит, никакой ключ нам не поможет."),
        edgar("Вальтер, ты дрожишь. Давай сюда сумку. Ещё успеешь вернуться домой."),
        young("А ты опять скажешь матери, что я испугался? Мне двадцать один, Эдгар. Я уже два года кормлю вас обоих."),
        edgar("Вот и дай старшему брату хоть раз заработать на ужин. Подсади меня к верхней печати.")
    )
    6 -> listOf(
        tale("Снова холодно. У ног Вальтера лежат две половинки кольца. Страж, согнувшись в низком проходе, тянется к старику."),
        if (choices[5] == '0') vivien("Вы обещали рассказать всё. Начните с того, что случилось с Эдгаром за дверью.")
        else felix("Он всё ждёт. Вальтер, посмотрите на его ладонь. Он держит её так же, как тогда."),
        walter("У нас на двоих было одно кольцо. Мамино. Когда мы ссорились, она клала его между нами на стол."),
        walter("Кто первый поднимет, тот и должен попросить прощения. Мне всегда удавалось пересидеть брата.")
    )
    7 -> listOf(
        if (choices[6] == '0') vivien("Я сложила листы по проколам от нитки. Вот последняя запись Вейна. Почерк меняется на середине слова.")
        else felix("Покупатель велел вырвать последнюю страницу. Я её даже ножом поддел. Прочитай, пока я не передумал."),
        tale("На полях сохранился отпечаток окровавленной ладони. В глубине котла колышется отражение потолочных балок лавки."),
        vivien("«Чтобы удержать их внизу, нужен кто-то, кто не уснёт. Я отдам котлу свой разум. Пока я вижу дверь, я смогу её удержать»."),
        tale("Вместо лица Вивьен в котле отражается знакомый зрачок. Девушка отдёргивает руку.", true),
        felix("Так это он всё это время на нас смотрел?"),
        vivien("Осталась ещё строчка. Еле видно. «Лавка была моей».")
    )
    else -> emptyList()
}

private fun List<StoryLine>.survivors(first: Boolean, second: Boolean) = filter {
    when (it.speaker) {
        StorySpeaker.VIVIEN, StorySpeaker.YOUNG -> first
        StorySpeaker.FELIX, StorySpeaker.EDGAR -> second
        else -> true
    }
}

internal fun Descent.turningPoint(first: Boolean, second: Boolean) = when (stage) {
    1 -> listOf(tale("За матовым стеклом проходит человек в железной маске. У двери он останавливается и прислушивается."),
        walter("Погасите… Нет. Уже поздно. Он услышал."),
        felix("А почему он тогда не входит? У него же ключи на поясе."))
    2 -> listOf(tale("На лямке вышито имя. Рядом с рюкзаком из земли торчит конец белой нитки. Она натягивается, и сумка ползёт по земле."),
        vivien("Резать бесполезно. Я перерезала одну, а из среза тут же выросли ещё две."))
    3 -> listOf(felix("Я проиграл деньги, которые вёз матери на выкуп дома. Хватило бы одного удачного вечера. Потом понадобилось два."),
        vivien("Ты хоть ей-то написал? Она ведь, наверное, каждый день выходит встречать почту."))
    4 -> listOf(tale("На восковом валике стоит дата и короткая пометка «Первый удачный опыт». Игла царапает воск."),
        elias("Сегодня за завтраком я вспомнил, как Марта пела, когда месила хлеб. Целых два куплета. Я побежал к соседям, чтобы хоть кому-нибудь спеть."),
        elias("У них лекарь. Их мальчишка с утра не может выговорить ни слова. Ему четыре года. Вчера ещё дразнил меня из-за забора."),
        vivien("На обеих склянках одна дата. На моей написано «Голос». На второй — адрес соседей."))
    5 -> listOf(emil("Стойте. Тут ещё один ряд знаков. Когда я работал у Вейна, их не было."),
        konrad("А когда он тебя выгнал, ты уверял, что знаешь здесь каждый гвоздь."),
        young("За дверцей кто-то скребётся. Сразу в нескольких местах. Эдгар, ты слышишь?"))
    6 -> listOf(tale("По обломку кольца проходит полоска света. Из темноты доносится сорванный голос Вейна."),
        elias("Парень, слышишь меня? Я не удержу их один. Встань у двери. Никого не выпускай!"),
        walter("Он ведь всегда делал, что просят. Даже когда самому больно."))
    7 -> listOf(walter("Первый год я ждал, что раны начнут затягиваться. На десятый мне удалили лёгкое. На тридцатый я перестал считать похороны друзей."),
        walter("А когда сердце останавливается, я снова там. Слышу, как он зовёт. Потом просыпаюсь и опять дышу."),
        felix("И сколько раз вы уже сюда возвращались, чтобы это кончилось?"),
        walter("Каждую весну. До лавки в этот раз дошёл впервые."))
    else -> emptyList()
}.survivors(first,second)

internal fun Descent.rescueScene(first: Boolean, second: Boolean) = when (stage) {
    1 -> listOf(tale("В подкладке рабочего фартука зашит ключ. На бирке выведено «Эмиль. Оранжерея»."),
        walter("Вот куда он его спрятал. А я весь дом обыскал."))
    2 -> listOf(tale("Ключ открывает железный ящик под корнями. Внутри сухая тетрадь. Кто-то вернулся сюда с улицы по свежему пеплу."),
        vivien("Эмиль рисовал на обеих сторонах листа. На просвет видны две одинаковые фигуры."))
    3 -> listOf(tale("Капля реактива растекается по бумаге. Между фигурами на чертеже проступает маленький медный колокол."),
        felix("Вон его шнур. Конец спрятан за плинтусом. Дёрнем, когда будем открывать дверь."))
    else -> emptyList()
}.survivors(first,second)

internal fun Descent.departure(first: Boolean = true, second: Boolean = true) = when (stage) {
    1 -> listOf(tale("В свете трёх ламп тень прилавка ложится поперёк пола. В ней одна за другой проступают ступени."),
        walter("Дальше я дорогу помню. Слева оранжерея. Справа спуск к воде."),
        vivien("А сколько раз вы здесь бывали, господин Крейн?"))
    2 -> listOf(tale("На дне третьего рюкзака лежит расписка с печатью в виде ласточки. Феликс прячет левую руку в карман."),
        walter("Ваших предшественников было трое. Заказчик у нас с ними, похоже, тоже был не один."))
    3 -> listOf(tale("Над паром на бумаге проступают слова. «За подлинные записи Вейна предъявителю прощаются все долги. Свидетелей сделки быть не должно»."),
        felix("Последней строчки в моём договоре не было. Клянусь."),
        vivien("Посмотри на свой лист над паром. Я подожду."))
    4 -> listOf(tale("За второй печатью хранятся сотни склянок. На каждой имя человека и то, чего он лишился."),
        vivien("Сон, аппетит, способность чувствовать боль… А куда он девал то, что люди сами хотели отдать?"),
        walter("Я видел, что стало с их голодом. Слышал, как их страх скрёб когтями по железу."),
        tale("Вальтер снимает с пальца кольцо. Рядом с ним на столе проступает отпечаток ключа. В обоих отражается одна и та же комната, залитая светом."))
    5 -> listOf(tale("Четвёртая печать падает. Железо выгибается наружу. Что-то огромное сбивает Эдгара с ног и уходит сквозь потолок. С улицы доносится первый крик."),
        konrad("Эмиль, оставь книги! У меня пальцы… Смотри, что с моими руками!"),
        emil("Беги к реке! Я вернусь за тетрадями, там должно быть написано, как их загнать обратно."),
        tale("Эдгар зажат под балкой. Он тянет Вальтеру руку. Между пальцами блестит крошечный флакон."),
        tale("Вальтер берётся за руку брата. Разгибает ему пальцы один за другим. Забирает флакон."),
        edgar("Ты чего?"),
        tale("Дверь захлопывается. Снаружи кто-то долго возится с засовом."))
    6 -> listOf(tale("Половинки сходятся на ладони старика. Под железной маской кто-то судорожно втягивает воздух."),
        walter("Эдгар? Я всё думал, что скажу, если ты меня узнаешь. Даже записал. Сейчас не могу вспомнить ни слова."),
        walter("Я соврал матери, что дверь захлопнулась сама. А я держал её снаружи. Всем весом. Пока ты не перестал стучать."),
        walter("Я выпил всё, прямо там, под дверью. Мне было так страшно умирать."),
        tale("Страж касается его щеки двумя пальцами. Когда Вальтер делает шаг к выходу, железная рука снова преграждает путь."))
    7 -> listOf(tale("Последний узел гаснет. На дне котла лежит обыкновенная жестяная ложка. На ручке нацарапано «Марта»."),
        walter("Я обещал заплатить за дорогу обратно. Деньги у трактирщика. Он отдаст их и без меня."),
        walter("Только не оставляйте его здесь одного, если можно. Я уже один раз так сделал."))
    else -> emptyList()
}.survivors(first,second)

internal val Descent.question get() = listOf(
    "Как пройти в глубь лавки?", "Каким путём спуститься?", "На что потратить собранные травы?",
    "Что сделать с остатком состава?", "За какой след ухватиться?", "Что сказать Вальтеру?",
    "Кому отдать тетрадь Вейна?", "Как распорядиться открытием Вейна?"
)[stage]

internal fun Descent.campTalk() = when (stage) {
    0 -> listOf(felix("Ты перчатку порвала. Дай-ка я…"),
        vivien("Вальтер уже зашил. Смотри, два стежка крестом. У отца точно так же выходило."),
        felix("А я всё думаю, от чего он так бежал, что даже не вернулся за ключом."),
        walter("Если хотите узнать, посмотрите в щель под дверью. Только не трогайте засов."),
        vivien("Он спит прямо на наших вещах. Феликс, передай мне щит. Только пряжками не звени."))
    1 -> listOf(vivien("Кажется, он всё ещё за нами смотрит. Когда я закрываю глаза, мне легче. Глупо, правда?"),
        felix("Я последние десять минут иду, глядя себе под ноги. Если увидишь, что впереди яма, дёрни за рукав."),
        walter("В канале дно ровное. Зато в саду у Вейна всегда стоял запас готовых зелий."))
    2 -> listOf(felix("Трое за три недели. Сколько ещё людей вы отправили за этой дрянью?"),
        walter("Одиннадцать. Я знаю их имена. Могу назвать, если хочешь."),
        vivien("Назовёте. Я запишу, пока кипит вода. Если найдём родных, им хоть будет куда прийти."))
    3 -> listOf(felix("Когда выйдем, можешь отдать меня городской страже. Только дай сначала написать матери."),
        vivien("Когда выйдем, сам ей всё расскажешь. Держи колбу ровно. Тут осталось на один опыт."),
        walter("Вейн таким составом снимал чары. А если натереть им кожу щита, она становится твёрдой, как сталь."))
    4 -> listOf(vivien("В отражении на столе стоит мой отец. Это его мастерская?"),
        felix("Я вижу четверых парней. Один похож на нашего нанимателя, только волосы ещё на месте."),
        walter("Вейн умел разливать воспоминания по бутылкам. Смотрите моими глазами. Не знаю, смогу ли я сам рассказать."),
        vivien("Тогда дайте кольцо. Я хочу увидеть, кто открыл дверь."))
    5 -> listOf(felix("Я всё ждал, когда вы вернётесь за ним. Даже когда мы уже очнулись здесь."),
        walter("Конрада нашли через три дня. Ему было двадцать шесть, а хоронили глубокого старика. Эмиля больше никто не видел."),
        vivien("Я спросила про вашего брата, Вальтер. Что вы сделали, когда оказались по другую сторону двери?"))
    6 -> listOf(vivien("Теперь я понимаю, почему в колбе не было осадка. Вейн сохранил то, что человек помнит о себе. Тело всё равно стареет."),
        felix("Я могу выкупить дом за одну эту тетрадь. И всю оставшуюся жизнь гадать, сколько таких домов опустело по моей вине."),
        walter("Мне пятьдесят восемь. Из них тридцать семь я хочу одного. Закрыть глаза и больше не проснуться у этой двери."))
    else -> buildList {
        add(felix("У меня в сумке лежит письмо матери. Начинается со слов «У меня всё хорошо». Третий месяц не могу дописать вторую строку."))
        add(vivien("Напиши, что тебе страшно. Мне вот страшно сжечь эти записи. Я всю жизнь мечтала найти хоть одну такую страницу."))
        add(walter("Если вернёте мою память в котёл, я смогу умереть. А Эдгар останется у двери."))
        if (secret) add(vivien("Погоди. У нас остался состав, и все восемь страниц здесь. Вальтер, мне понадобится ваш голос. Назовите брата, когда я начну читать с конца."))
    }
}
