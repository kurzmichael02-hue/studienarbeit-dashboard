package de.dhbw.reisedashboard.config;

import de.dhbw.reisedashboard.model.Lektion;
import de.dhbw.reisedashboard.model.Sprache;
import de.dhbw.reisedashboard.model.Vokabel;
import de.dhbw.reisedashboard.repository.LektionRepository;
import de.dhbw.reisedashboard.repository.SpracheRepository;
import de.dhbw.reisedashboard.repository.VokabelRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * Legt beim Start die Startdaten an, damit die App nicht leer ist: drei Sprachen (Russisch,
 * Japanisch, Koreanisch) mit je einer Lektion aus Reise-Grundwoertern und drei Lektionen mit
 * Wendungen fuer Reisesituationen (Flughafen, Restaurant, Taxi). Angelegt wird nur, was noch
 * fehlt, damit sich bei einem Neustart nichts verdoppelt.
 * Die Umschrift orientiert sich an ISO 9, Hepburn und Revised Romanization, schreibt aber ohne
 * diakritische Zeichen (zh, ou) und einzelne Woerter lautnah (Jeda).
 */
@Component
public class Startdaten implements ApplicationRunner {

    private final SpracheRepository spracheRepository;
    private final LektionRepository lektionRepository;
    private final VokabelRepository vokabelRepository;

    public Startdaten(SpracheRepository spracheRepository, LektionRepository lektionRepository,
                      VokabelRepository vokabelRepository) {
        this.spracheRepository = spracheRepository;
        this.lektionRepository = lektionRepository;
        this.vokabelRepository = vokabelRepository;
    }

    // Eine Transaktion um alles: bricht der Start mittendrin ab, bleibt sonst eine Lektion mit
    // halbem Wortbestand liegen. Weil es sie dann schon gibt, wuerde sie nie mehr aufgefuellt.
    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        lektionMit("Russisch", "Erste Woerter", new String[][]{
                {"Hallo", "Здравствуйте", "Zdravstvujte"},
                {"Guten Morgen", "Доброе утро", "Dobroe utro"},
                {"Tschuess", "Пока", "Poka"},
                {"Danke", "Спасибо", "Spasibo"},
                {"Bitte", "Пожалуйста", "Pozhalujsta"},
                {"Ja", "Да", "Da"},
                {"Nein", "Нет", "Net"},
                {"Entschuldigung", "Извините", "Izvinite"},
                {"Eins", "Один", "Odin"},
                {"Zwei", "Два", "Dva"},
                {"Drei", "Три", "Tri"},
                {"Wasser", "Вода", "Voda"},
                {"Essen", "Еда", "Jeda"},
                {"Bahnhof", "Вокзал", "Vokzal"},
                {"Toilette", "Туалет", "Tualet"},
                {"Was kostet das", "Сколько это стоит", "Skolko eto stoit"},
        });

        lektionMit("Japanisch", "Erste Woerter", new String[][]{
                {"Hallo", "こんにちは", "Konnichiwa"},
                {"Guten Morgen", "おはよう", "Ohayou"},
                {"Tschuess", "さようなら", "Sayounara"},
                {"Danke", "ありがとう", "Arigatou"},
                {"Ja", "はい", "Hai"},
                {"Nein", "いいえ", "Iie"},
                {"Entschuldigung", "すみません", "Sumimasen"},
                {"Eins", "一", "Ichi"},
                {"Zwei", "二", "Ni"},
                {"Drei", "三", "San"},
                {"Wasser", "水", "Mizu"},
                {"Essen", "たべもの", "Tabemono"},
                {"Bahnhof", "駅", "Eki"},
                {"Toilette", "トイレ", "Toire"},
                {"Wo ist", "どこですか", "Doko desu ka"},
                {"Wie viel", "いくら", "Ikura"},
        });

        lektionMit("Koreanisch", "Erste Woerter", new String[][]{
                {"Hallo", "안녕하세요", "Annyeonghaseyo"},
                {"Guten Morgen", "좋은 아침", "Joeun achim"},
                {"Tschuess", "안녕히 가세요", "Annyeonghi gaseyo"},
                {"Danke", "감사합니다", "Gamsahamnida"},
                {"Ja", "네", "Ne"},
                {"Nein", "아니요", "Aniyo"},
                {"Entschuldigung", "죄송합니다", "Joesonghamnida"},
                {"Eins", "하나", "Hana"},
                {"Zwei", "둘", "Dul"},
                {"Drei", "셋", "Set"},
                {"Wasser", "물", "Mul"},
                {"Essen", "음식", "Eumsik"},
                {"Bahnhof", "역", "Yeok"},
                {"Toilette", "화장실", "Hwajangsil"},
                {"Wo ist", "어디예요", "Eodiyeyo"},
                {"Wie viel", "얼마예요", "Eolmayeyo"},
        });

        lektionMit("Russisch", "Am Flughafen", new String[][]{
                {"Wo ist der Check-in", "Где регистрация", "Gde registracija"},
                {"Wo ist das Gate", "Где выход на посадку", "Gde vyhod na posadku"},
                {"Hier ist mein Pass", "Вот мой паспорт", "Vot moj pasport"},
                {"Mein Koffer ist nicht angekommen", "Мой чемодан не прибыл", "Moj chemodan ne pribyl"},
                {"Ich habe nichts zu verzollen", "Мне нечего декларировать", "Mne nechego deklarirovat"},
                {"Wo kann ich Geld wechseln", "Где можно обменять деньги", "Gde mozhno obmenjat dengi"},
                {"Wo ist der Ausgang", "Где выход", "Gde vyhod"},
                {"Wie komme ich in die Stadt", "Как добраться до центра города", "Kak dobratsja do centra goroda"},
        });

        lektionMit("Russisch", "Im Restaurant", new String[][]{
                {"Wir sind zu zweit", "Нас двое", "Nas dvoe"},
                {"Die Speisekarte bitte", "Меню, пожалуйста", "Menju, pozhalujsta"},
                {"Ich nehme das hier", "Я возьму вот это", "Ja vozmu vot eto"},
                {"Ein Wasser bitte", "Воду, пожалуйста", "Vodu, pozhalujsta"},
                {"Ich esse kein Fleisch", "Я не ем мясо", "Ja ne jem mjaso"},
                {"Das war sehr lecker", "Было очень вкусно", "Bylo ochen vkusno"},
                {"Die Rechnung bitte", "Счёт, пожалуйста", "Schjot, pozhalujsta"},
                {"Kann ich mit Karte zahlen", "Можно оплатить картой", "Mozhno oplatit kartoj"},
        });

        lektionMit("Russisch", "Im Taxi", new String[][]{
                {"Zu dieser Adresse bitte", "По этому адресу, пожалуйста", "Po etomu adresu, pozhalujsta"},
                {"Zum Flughafen bitte", "В аэропорт, пожалуйста", "V aeroport, pozhalujsta"},
                {"Zum Bahnhof bitte", "На вокзал, пожалуйста", "Na vokzal, pozhalujsta"},
                {"Wie lange dauert die Fahrt", "Сколько ехать", "Skolko jehat"},
                {"Was kostet die Fahrt", "Сколько стоит поездка", "Skolko stoit poezdka"},
                {"Bitte halten Sie hier", "Остановите здесь, пожалуйста", "Ostanovite zdes, pozhalujsta"},
                {"Bitte schalten Sie das Taxameter ein", "Включите счётчик, пожалуйста", "Vkljuchite schjotchik, pozhalujsta"},
                {"Eine Quittung bitte", "Чек, пожалуйста", "Chek, pozhalujsta"},
        });

        lektionMit("Japanisch", "Am Flughafen", new String[][]{
                {"Wo ist der Check-in", "チェックインはどこですか", "Chekkuin wa doko desu ka"},
                {"Wo ist das Gate", "搭乗口はどこですか", "Toujouguchi wa doko desu ka"},
                {"Hier ist mein Pass", "これが私のパスポートです", "Kore ga watashi no pasupooto desu"},
                {"Mein Koffer ist nicht angekommen", "スーツケースが届いていません", "Suutsukeesu ga todoite imasen"},
                {"Ich habe nichts zu verzollen", "申告するものはありません", "Shinkoku suru mono wa arimasen"},
                {"Wo kann ich Geld wechseln", "両替はどこでできますか", "Ryougae wa doko de dekimasu ka"},
                {"Wo ist der Ausgang", "出口はどこですか", "Deguchi wa doko desu ka"},
                {"Wie komme ich in die Stadt", "市内へはどう行けばいいですか", "Shinai e wa dou ikeba ii desu ka"},
        });

        lektionMit("Japanisch", "Im Restaurant", new String[][]{
                {"Wir sind zu zweit", "二人です", "Futari desu"},
                {"Die Speisekarte bitte", "メニューをお願いします", "Menyuu o onegai shimasu"},
                {"Ich nehme das hier", "これをください", "Kore o kudasai"},
                {"Ein Wasser bitte", "お水をください", "Omizu o kudasai"},
                {"Ich esse kein Fleisch", "肉は食べません", "Niku wa tabemasen"},
                {"Das war sehr lecker", "とてもおいしかったです", "Totemo oishikatta desu"},
                {"Die Rechnung bitte", "お会計をお願いします", "Okaikei o onegai shimasu"},
                {"Kann ich mit Karte zahlen", "カードで払えますか", "Kaado de haraemasu ka"},
        });

        lektionMit("Japanisch", "Im Taxi", new String[][]{
                {"Zu dieser Adresse bitte", "この住所までお願いします", "Kono juusho made onegai shimasu"},
                {"Zum Flughafen bitte", "空港までお願いします", "Kuukou made onegai shimasu"},
                {"Zum Bahnhof bitte", "駅までお願いします", "Eki made onegai shimasu"},
                {"Wie lange dauert die Fahrt", "どのくらいかかりますか", "Dono kurai kakarimasu ka"},
                {"Was kostet die Fahrt", "いくらかかりますか", "Ikura kakarimasu ka"},
                {"Bitte halten Sie hier", "ここで止めてください", "Koko de tomete kudasai"},
                {"Bitte schalten Sie das Taxameter ein", "メーターを使ってください", "Meetaa o tsukatte kudasai"},
                {"Eine Quittung bitte", "領収書をお願いします", "Ryoushuusho o onegai shimasu"},
        });

        lektionMit("Koreanisch", "Am Flughafen", new String[][]{
                {"Wo ist der Check-in", "체크인은 어디예요", "Chekeuineun eodiyeyo"},
                {"Wo ist das Gate", "탑승구는 어디예요", "Tapseungguneun eodiyeyo"},
                {"Hier ist mein Pass", "여기 제 여권이에요", "Yeogi je yeogwonieyo"},
                {"Mein Koffer ist nicht angekommen", "제 캐리어가 안 나왔어요", "Je kaeriega an nawasseoyo"},
                {"Ich habe nichts zu verzollen", "신고할 것이 없어요", "Singohal geosi eopseoyo"},
                {"Wo kann ich Geld wechseln", "환전은 어디서 해요", "Hwanjeoneun eodiseo haeyo"},
                {"Wo ist der Ausgang", "출구는 어디예요", "Chulguneun eodiyeyo"},
                {"Wie komme ich in die Stadt", "시내에 어떻게 가요", "Sinaee eotteoke gayo"},
        });

        lektionMit("Koreanisch", "Im Restaurant", new String[][]{
                {"Wir sind zu zweit", "두 명이에요", "Du myeongieyo"},
                {"Die Speisekarte bitte", "메뉴판 주세요", "Menyupan juseyo"},
                {"Ich nehme das hier", "이거 주세요", "Igeo juseyo"},
                {"Ein Wasser bitte", "물 주세요", "Mul juseyo"},
                {"Ich esse kein Fleisch", "저는 고기를 안 먹어요", "Jeoneun gogireul an meogeoyo"},
                {"Das war sehr lecker", "정말 맛있었어요", "Jeongmal masisseosseoyo"},
                {"Die Rechnung bitte", "계산서 주세요", "Gyesanseo juseyo"},
                {"Kann ich mit Karte zahlen", "카드로 계산할 수 있어요", "Kadeuro gyesanhal su isseoyo"},
        });

        lektionMit("Koreanisch", "Im Taxi", new String[][]{
                {"Zu dieser Adresse bitte", "이 주소로 가 주세요", "I jusoro ga juseyo"},
                {"Zum Flughafen bitte", "공항으로 가 주세요", "Gonghangeuro ga juseyo"},
                {"Zum Bahnhof bitte", "역으로 가 주세요", "Yeogeuro ga juseyo"},
                {"Wie lange dauert die Fahrt", "얼마나 걸려요", "Eolmana geollyeoyo"},
                {"Was kostet die Fahrt", "요금이 얼마예요", "Yogeumi eolmayeyo"},
                {"Bitte halten Sie hier", "여기서 세워 주세요", "Yeogiseo sewo juseyo"},
                {"Bitte schalten Sie das Taxameter ein", "미터기를 켜 주세요", "Miteogireul kyeo juseyo"},
                {"Eine Quittung bitte", "영수증 주세요", "Yeongsujeung juseyo"},
        });
    }

    // Legt nur an, was fehlt: Eine Datenbank aus einer aelteren Version bekommt so die Lektionen,
    // die seitdem dazugekommen sind, ohne dass die vorhandenen ein zweites Mal entstehen.
    private void lektionMit(String spracheName, String lektionName, String[][] woerter) {
        Sprache sprache = spracheRepository.findFirstByName(spracheName)
                .orElseGet(() -> spracheRepository.save(new Sprache(spracheName)));
        for (Lektion vorhandene : lektionRepository.findBySprache(sprache)) {
            if (vorhandene.getName().equals(lektionName)) {
                return;
            }
        }
        Lektion lektion = lektionRepository.save(new Lektion(sprache, lektionName));
        List<Vokabel> vokabeln = new ArrayList<>();
        for (String[] w : woerter) {
            vokabeln.add(new Vokabel(lektion, w[0], w[1], w[2]));
        }
        vokabelRepository.saveAll(vokabeln);
    }
}
