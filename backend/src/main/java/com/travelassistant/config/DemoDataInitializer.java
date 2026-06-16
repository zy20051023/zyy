package com.travelassistant.config;

import com.travelassistant.model.Food;
import com.travelassistant.model.Hotel;
import com.travelassistant.model.ScenicSpot;
import com.travelassistant.repository.FoodRepository;
import com.travelassistant.repository.HotelRepository;
import com.travelassistant.repository.ScenicSpotRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class DemoDataInitializer implements CommandLineRunner {
    private final ScenicSpotRepository scenicSpotRepository;
    private final HotelRepository hotelRepository;
    private final FoodRepository foodRepository;

    public DemoDataInitializer(ScenicSpotRepository scenicSpotRepository,
                               HotelRepository hotelRepository,
                               FoodRepository foodRepository) {
        this.scenicSpotRepository = scenicSpotRepository;
        this.hotelRepository = hotelRepository;
        this.foodRepository = foodRepository;
    }

    @Override
    public void run(String... args) {
        saveMissingScenicSpots(defaultScenicSpots());
        saveMissingHotels(defaultHotels());
        saveMissingFoods(defaultFoods());
    }

    private void saveMissingScenicSpots(List<ScenicSpot> defaultItems) {
        List<ScenicSpot> missing = new ArrayList<>();
        for (ScenicSpot item : defaultItems) {
            if (scenicSpotRepository.findFirstByCityAndName(item.getCity(), item.getName()).isEmpty()) {
                missing.add(item);
            }
        }
        if (!missing.isEmpty()) {
            scenicSpotRepository.saveAll(missing);
        }
    }

    private void saveMissingHotels(List<Hotel> defaultItems) {
        List<Hotel> missing = new ArrayList<>();
        for (Hotel item : defaultItems) {
            boolean exists = hotelRepository.findByCity(item.getCity()).stream()
                    .anyMatch(existing -> item.getName().equals(existing.getName()));
            if (!exists) {
                missing.add(item);
            }
        }
        if (!missing.isEmpty()) {
            hotelRepository.saveAll(missing);
        }
    }

    private void saveMissingFoods(List<Food> defaultItems) {
        List<Food> missing = new ArrayList<>();
        for (Food item : defaultItems) {
            boolean exists = foodRepository.findByCity(item.getCity()).stream()
                    .anyMatch(existing -> item.getName().equals(existing.getName()));
            if (!exists) {
                missing.add(item);
            }
        }
        if (!missing.isEmpty()) {
            foodRepository.saveAll(missing);
        }
    }

    private List<ScenicSpot> defaultScenicSpots() {
        return List.of(
                new ScenicSpot("成都", "宽窄巷子", "历史文化", "历史文化,拍照打卡,美食", "青羊区长顺街", 0, 4.5, 92, 2, "成都代表性历史街区，适合初到成都感受城市烟火气"),
                new ScenicSpot("成都", "武侯祠", "历史文化", "历史文化,博物馆", "武侯区武侯祠大街", 50, 4.6, 88, 2, "三国文化代表景点，适合喜欢历史文化的游客"),
                new ScenicSpot("成都", "锦里古街", "美食街区", "美食,夜景,拍照打卡", "武侯区武侯祠旁", 0, 4.4, 90, 2, "夜间氛围好，美食和伴手礼集中"),
                new ScenicSpot("成都", "成都大熊猫繁育研究基地", "亲子自然", "亲子,自然风景,拍照打卡", "成华区熊猫大道", 55, 4.8, 98, 4, "成都最具辨识度景点，适合家庭和首次到访用户"),
                new ScenicSpot("成都", "人民公园", "休闲", "休闲娱乐,本地生活", "青羊区祠堂街", 0, 4.5, 84, 2, "适合喝茶、休息，体验成都慢生活"),
                new ScenicSpot("成都", "太古里", "购物商圈", "购物,拍照打卡,美食", "锦江区中纱帽街", 0, 4.6, 94, 2, "商圈成熟，适合晚间逛街和拍照"),
                new ScenicSpot("重庆", "洪崖洞", "夜景", "夜景,拍照打卡,美食", "渝中区嘉陵江滨江路", 0, 4.6, 98, 2, "重庆夜景代表，适合晚上安排"),
                new ScenicSpot("重庆", "磁器口古镇", "历史文化", "历史文化,美食,购物", "沙坪坝区磁南街", 0, 4.3, 88, 3, "老街、小吃和民俗体验集中"),
                new ScenicSpot("重庆", "李子坝轻轨站", "城市打卡", "拍照打卡,城市景观", "渝中区李子坝", 0, 4.4, 90, 1, "轻轨穿楼打卡点，耗时短适合顺路安排"),
                new ScenicSpot("重庆", "长江索道", "城市景观", "夜景,拍照打卡", "渝中区新华路", 30, 4.5, 87, 1, "从空中看两江景观，体验感强"),
                new ScenicSpot("北京", "故宫博物院", "博物馆", "历史文化,博物馆,拍照打卡", "东城区景山前街", 60, 4.8, 99, 5, "北京历史文化核心景点，需要提前预约"),
                new ScenicSpot("北京", "天安门广场", "历史文化", "历史文化,拍照打卡", "东城区东长安街", 0, 4.7, 95, 2, "北京核心地标，适合用户点名想去天安门时优先安排"),
                new ScenicSpot("北京", "天坛公园", "历史文化", "历史文化,自然风景", "东城区天坛东路", 34, 4.7, 91, 3, "建筑和公园体验兼具，适合上午游览"),
                new ScenicSpot("北京", "什刹海", "休闲街区", "夜景,休闲娱乐,美食", "西城区地安门西大街", 0, 4.5, 88, 2, "适合傍晚散步和晚餐安排"),
                new ScenicSpot("厦门", "鼓浪屿", "海岛风景", "自然风景,历史文化,拍照打卡", "思明区鼓浪屿", 0, 4.7, 96, 5, "厦门代表性海岛，适合慢节奏深度游"),
                new ScenicSpot("厦门", "厦门大学周边", "城市漫游", "拍照打卡,历史文化", "思明区思明南路", 0, 4.4, 85, 2, "校园周边和街区适合轻松漫游"),
                new ScenicSpot("厦门", "曾厝垵", "美食街区", "美食,购物,夜景", "思明区环岛南路", 0, 4.2, 82, 2, "小吃和民宿集中，适合晚间活动"),
                new ScenicSpot("杭州", "西湖", "自然风景", "自然风景,历史文化,拍照打卡", "西湖区龙井路", 0, 4.8, 99, 5, "杭州核心景区，适合按片区慢慢游览"),
                new ScenicSpot("杭州", "灵隐寺", "历史文化", "历史文化,自然风景", "西湖区法云弄", 75, 4.7, 92, 3, "文化氛围浓，适合上午错峰游览"),
                new ScenicSpot("杭州", "河坊街", "美食街区", "美食,购物,历史文化", "上城区河坊街", 0, 4.3, 84, 2, "适合晚餐和伴手礼采购"),
                new ScenicSpot("洛阳", "白马寺", "历史文化", "历史文化,寺庙", "洛龙区白马寺镇", 35, 4.6, 88, 2, "中国佛教代表性寺院，适合用户点名想去时优先安排"),
                new ScenicSpot("洛阳", "龙门石窟", "世界遗产", "历史文化,自然风景,拍照打卡", "洛龙区龙门大道", 90, 4.8, 96, 3, "洛阳代表性世界遗产，适合文化深度游"),
                new ScenicSpot("洛阳", "洛阳博物馆", "博物馆", "历史文化,博物馆", "洛龙区聂泰路", 0, 4.7, 90, 2, "适合了解洛阳城市历史，室内项目适合调节节奏"),
                new ScenicSpot("洛阳", "洛邑古城", "历史街区", "历史文化,夜景,美食,拍照打卡", "老城区九都路与柳林街交叉口", 0, 4.5, 86, 2, "适合傍晚散步、夜景和老城氛围体验"),
                new ScenicSpot("洛阳", "应天门遗址博物馆", "遗址博物馆", "历史文化,博物馆,拍照打卡", "定鼎南路", 0, 4.5, 85, 2, "隋唐洛阳城代表地标，适合与老城片区顺路安排"),
                new ScenicSpot("洛阳", "关林景区", "历史文化", "历史文化,三国文化", "关林南街", 40, 4.4, 82, 2, "适合与龙门石窟、洛阳博物馆形成南线文化路线")
        );
    }

    private List<Hotel> defaultHotels() {
        return List.of(
                new Hotel("成都", "春熙路舒适酒店", "春熙路/太古里", "舒适型", 360, 4.6, "靠近商圈和地铁，晚间活动方便"),
                new Hotel("成都", "文殊院地铁经济酒店", "文殊院", "经济型", 220, 4.4, "性价比高，适合预算有限用户"),
                new Hotel("成都", "宽窄巷子精品民宿", "宽窄巷子", "民宿", 420, 4.5, "适合拍照和体验老成都街区"),
                new Hotel("重庆", "解放碑江景酒店", "解放碑", "舒适型", 380, 4.6, "到洪崖洞和商圈便利"),
                new Hotel("重庆", "观音桥经济酒店", "观音桥", "经济型", 240, 4.3, "交通方便，餐饮选择多"),
                new Hotel("北京", "前门舒适酒店", "前门/天安门", "舒适型", 520, 4.5, "适合故宫、天坛等核心路线"),
                new Hotel("北京", "雍和宫地铁酒店", "雍和宫", "经济型", 360, 4.4, "地铁便利，文化景点集中"),
                new Hotel("厦门", "中山路舒适酒店", "中山路", "舒适型", 330, 4.5, "去码头和美食街方便"),
                new Hotel("厦门", "曾厝垵民宿", "曾厝垵", "民宿", 260, 4.3, "靠近海边，适合年轻用户"),
                new Hotel("杭州", "湖滨银泰酒店", "湖滨商圈", "舒适型", 430, 4.6, "靠近西湖和商圈"),
                new Hotel("杭州", "武林广场经济酒店", "武林广场", "经济型", 260, 4.4, "地铁便利，适合控制预算"),
                new Hotel("洛阳", "洛阳舒适酒店", "洛阳站", "舒适型", 300, 4.5, "靠近交通枢纽，方便寄存行李和跨区游览"),
                new Hotel("洛阳", "老城精品民宿", "洛阳老城", "民宿", 260, 4.4, "靠近老城餐饮和夜间散步区域")
        );
    }

    private List<Food> defaultFoods() {
        return List.of(
                new Food("成都", "成都火锅", "春熙路/玉林", "本地特色,辣味", 120, "成都代表美食，适合作为第一晚正式晚餐"),
                new Food("成都", "担担面", "文殊院/建设路", "小吃,本地特色", 20, "价格友好，适合作为午餐或加餐"),
                new Food("成都", "钵钵鸡", "宽窄巷子/锦里", "小吃,辣味", 45, "选择丰富，适合朋友或情侣分享"),
                new Food("重庆", "重庆小面", "解放碑", "小吃,辣味", 18, "早餐或简餐都合适，成本低"),
                new Food("重庆", "重庆火锅", "解放碑/观音桥", "本地特色,辣味", 130, "重庆最具代表性的晚餐选择"),
                new Food("北京", "北京烤鸭", "前门/王府井", "本地特色", 180, "适合安排为正餐体验"),
                new Food("北京", "炸酱面", "胡同街区", "小吃,本地特色", 35, "经典北京味道，午餐很合适"),
                new Food("北京", "铜锅涮肉", "什刹海", "本地特色,涮肉", 130, "适合晚餐慢慢吃，和面食类午餐错开"),
                new Food("北京", "卤煮火烧", "前门", "小吃,本地特色", 45, "适合午餐或下午补充体力，不建议作为唯一晚餐"),
                new Food("厦门", "沙茶面", "中山路", "本地特色,小吃", 35, "厦门代表小吃，适合作为午餐"),
                new Food("厦门", "海蛎煎", "曾厝垵", "小吃,本地特色", 30, "适合夜间小吃街体验"),
                new Food("杭州", "西湖醋鱼", "湖滨/河坊街", "本地特色,清淡", 120, "杭州传统菜，适合正式午餐"),
                new Food("杭州", "片儿川", "武林/湖滨", "小吃,本地特色", 28, "杭州特色面食，适合早餐或午餐"),
                new Food("洛阳", "洛阳水席", "老城", "宴席,本地特色", 60, "洛阳代表性宴席菜，适合作为正餐体验"),
                new Food("洛阳", "白马寺驴肉汤", "白马寺镇", "汤,本地特色", 28, "靠近白马寺，适合当天就近安排"),
                new Food("洛阳", "牡丹燕菜", "老城", "本地特色,传统菜", 55, "洛阳传统菜品，可与水席错开安排避免重复"),
                new Food("洛阳", "不翻汤", "老城十字街", "小吃,汤,本地特色", 18, "适合午餐或逛老城时加餐，和正餐水席区分开"),
                new Food("洛阳", "浆面条", "西工小街", "面食,本地特色", 20, "洛阳特色面食，适合安排成轻量午餐"),
                new Food("洛阳", "锅贴", "西工小街", "小吃,本地特色", 25, "适合作为晚间小吃或与老城散步搭配")
        );
    }
}
