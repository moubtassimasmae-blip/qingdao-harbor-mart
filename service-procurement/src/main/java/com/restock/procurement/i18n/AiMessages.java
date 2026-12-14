package com.restock.procurement.i18n;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Message catalog for the AI Restock Advisor so both the LLM-backed mode and the built-in
 * smart fallback answer in the merchant's selected language.
 *
 * <p>Supported locales: {@code en}, {@code zh-CN}, {@code zh-HK}, {@code ar}, {@code fr},
 * {@code ko}, {@code es}. Unknown / blank locales fall back to {@code en}.</p>
 *
 * <p>Templates use {@link String#format} placeholders ({@code %s}); argument order is documented
 * at each key's call site in {@code AiAgentServiceImpl}.</p>
 */
public final class AiMessages {

    public static final String DEFAULT_LOCALE = "en";

    /** Locale codes supported by the console, in display order. */
    public static final List<String> SUPPORTED =
            List.of("en", "zh-CN", "zh-HK", "ar", "fr", "ko", "es");

    private static final Map<String, Map<String, String>> BUNDLES = new LinkedHashMap<>();

    static {
        BUNDLES.put("en", en());
        BUNDLES.put("zh-CN", zhCn());
        BUNDLES.put("zh-HK", zhHk());
        BUNDLES.put("ar", ar());
        BUNDLES.put("fr", fr());
        BUNDLES.put("ko", ko());
        BUNDLES.put("es", es());
    }

    private AiMessages() {
    }

    /** Normalise a requested locale to a supported code, defaulting to {@code en}. */
    public static String normalize(String locale) {
        if (locale == null) {
            return DEFAULT_LOCALE;
        }
        String trimmed = locale.trim();
        for (String supported : SUPPORTED) {
            if (supported.equalsIgnoreCase(trimmed)) {
                return supported;
            }
        }
        String base = trimmed.toLowerCase(java.util.Locale.ROOT);
        if (base.startsWith("zh")) {
            return base.contains("hk") || base.contains("tw") || base.contains("hant")
                    ? "zh-HK" : "zh-CN";
        }
        if (base.startsWith("ar")) {
            return "ar";
        }
        if (base.startsWith("fr")) {
            return "fr";
        }
        if (base.startsWith("ko")) {
            return "ko";
        }
        if (base.startsWith("es")) {
            return "es";
        }
        return DEFAULT_LOCALE;
    }

    /** Look up a template for the locale (falling back to English) and format its arguments. */
    public static String t(String locale, String key, Object... args) {
        Map<String, String> bundle = BUNDLES.getOrDefault(normalize(locale), BUNDLES.get(DEFAULT_LOCALE));
        String template = bundle.get(key);
        if (template == null) {
            template = BUNDLES.get(DEFAULT_LOCALE).get(key);
        }
        if (template == null) {
            return key;
        }
        return args == null || args.length == 0 ? template : String.format(template, args);
    }

    /** Suggested follow-up prompts localised for the copilot chips. */
    public static List<String> suggestions(String locale) {
        return List.of(
                t(locale, "sug.recommend"),
                t(locale, "sug.quote"),
                t(locale, "sug.order"),
                t(locale, "sug.analyze"),
                t(locale, "sug.summary"),
                t(locale, "sug.cancel"));
    }

    /** Human-readable language name used to instruct the external LLM. */
    public static String languageName(String locale) {
        return t(locale, "lang.name");
    }

    private static Map<String, String> bundle() {
        return new LinkedHashMap<>();
    }

    private static Map<String, String> en() {
        Map<String, String> m = bundle();
        m.put("lang.name", "English");
        m.put("rec.none", "I could not find any bulk catalog products to recommend. Start service-warehouse and try again.");
        m.put("rec.header", "Live read of your store and the warehouse:");
        m.put("rec.store", "• Store: %s (%s) — credit %s");
        m.put("rec.promo", "• Active promo: bulk.discount.rate = %s  (tier ×%s)");
        m.put("rec.candidate", "• Top candidate: %s — %s, only %s units left (MOQ %s)");
        m.put("rec.reco", "Recommendation: restock %s units of %s at ≈ %s/unit = %s. ");
        m.put("rec.fits", "This fits your credit — about %s units are affordable within budget.");
        m.put("rec.tight", "Note: your credit only covers %s units, below the MOQ of %s.");
        m.put("quote.needSku", "To price a restock please name the SKU, e.g. \"Quote 10 cartons of SKU-1001\". Available SKUs: %s.");
        m.put("quote.header", "Quote for %s × %s (%s):");
        m.put("quote.list", "• List price %s × tier ×%s × promo %s = %s/unit");
        m.put("quote.total", "• Total: %s");
        m.put("quote.stock", "• MOQ: %s, available stock: %s");
        m.put("quote.belowMoq", "⚠ Below MOQ — the smallest acceptable order is %s.");
        m.put("quote.exceed", "⚠ This exceeds your credit balance of %s.");
        m.put("quote.within", "✓ Within your credit balance of %s. Say \"order %s of %s\" to place it.");
        m.put("create.unknownSku", "Unknown SKU '%s'. Available SKUs: %s.");
        m.put("create.dupHead", "That order was already placed (idempotent replay) — no duplicate stock or credit movement.");
        m.put("create.okHead", "Restock order placed successfully.");
        m.put("create.orderNo", "• Order No: %s");
        m.put("create.line", "• %s × %s (%s)");
        m.put("create.total", "• Total: %s");
        m.put("create.status", "• Status: %s, served by warehouse node %s");
        m.put("create.fail", "I could not place that order: %s (the attempt was rolled back, so no stock or credit was moved).");
        m.put("cancel.none", "You have no APPROVED restock orders to cancel right now.");
        m.put("cancel.head", "Cancelled your latest order.");
        m.put("cancel.orderNo", "• Order No: %s");
        m.put("cancel.refund", "• Refunded credit: %s");
        m.put("cancel.restored", "• Stock restored to warehouse node %s");
        m.put("cancel.status", "• Status: %s");
        m.put("cancel.fail", "I could not cancel order %s: %s");
        m.put("summary.none", "You have no restock orders yet. Try \"Restock 10 units of SKU-1001\".");
        m.put("summary.header", "Summary of your %s most recent restock orders (by status: %s):");
        m.put("summary.line", "• %s — %s × %s · %s · %s");
        m.put("llm.empty", "I have gathered the live context; please rephrase your request so I can act on it.");
        m.put("trace.store", "Store '%s' (%s), credit %s");
        m.put("trace.catalog", "%s catalog product(s), bulk.discount.rate=%s");
        m.put("trace.orders", "%s recent restock order(s) for this store");
        m.put("trace.quote", "Quoted %s x %s = %s");
        m.put("trace.createDup", "Idempotent replay → %s (%s x %s, %s)");
        m.put("trace.createOk", "Created order %s (%s x %s, %s)");
        m.put("trace.rejected", "Rejected: %s");
        m.put("trace.cancelled", "Cancelled %s (stock restored, credit refunded %s)");
        m.put("trace.summarized", "Summarized %s orders");
        m.put("trace.quoteComputed", "Quote computed");
        m.put("trace.created", "Created order %s");
        m.put("trace.cancelledSimple", "Cancelled %s");
        m.put("sug.recommend", "Recommend optimal restock");
        m.put("sug.quote", "Quote 10 cartons of SKU-1001");
        m.put("sug.order", "Order 6 cartons of SKU-1001");
        m.put("sug.analyze", "Analyze my credit and active promo");
        m.put("sug.summary", "Summarize recent orders");
        m.put("sug.cancel", "Cancel my latest order");
        return m;
    }

    private static Map<String, String> zhCn() {
        Map<String, String> m = bundle();
        m.put("lang.name", "简体中文");
        m.put("rec.none", "我暂时找不到可推荐的大宗商品。请启动 service-warehouse 后重试。");
        m.put("rec.header", "门店与仓库的实时数据：");
        m.put("rec.store", "• 门店：%s（%s）—— 信用额度 %s");
        m.put("rec.promo", "• 当前促销：bulk.discount.rate = %s（会员 ×%s）");
        m.put("rec.candidate", "• 首选商品：%s —— %s，仅剩 %s 件（起订量 %s）");
        m.put("rec.reco", "推荐：补货 %s 件 %s，单价约 %s = 合计 %s。");
        m.put("rec.fits", "该方案在信用额度内 —— 预算大约可补 %s 件。");
        m.put("rec.tight", "提示：您的信用额度仅够 %s 件，低于起订量 %s。");
        m.put("quote.needSku", "如需报价，请指明 SKU，例如“报价 10 箱 SKU-1001”。可用 SKU：%s。");
        m.put("quote.header", "%s × %s（%s）的报价：");
        m.put("quote.list", "• 标价 %s × 会员 ×%s × 促销 %s = %s/件");
        m.put("quote.total", "• 合计：%s");
        m.put("quote.stock", "• 起订量：%s，可用库存：%s");
        m.put("quote.belowMoq", "⚠ 低于起订量 —— 最小可下单数量为 %s。");
        m.put("quote.exceed", "⚠ 该金额超出您的信用额度 %s。");
        m.put("quote.within", "✓ 在信用额度 %s 之内。输入“下单 %s 件 %s”即可提交。");
        m.put("create.unknownSku", "未知 SKU“%s”。可用 SKU：%s。");
        m.put("create.dupHead", "该订单已提交过（幂等重放）—— 未重复扣减库存或额度。");
        m.put("create.okHead", "补货订单已成功提交。");
        m.put("create.orderNo", "• 订单号：%s");
        m.put("create.line", "• %s × %s（%s）");
        m.put("create.total", "• 合计：%s");
        m.put("create.status", "• 状态：%s，由仓库节点 %s 处理");
        m.put("create.fail", "无法提交该订单：%s（已回滚，库存与额度均未变动）。");
        m.put("cancel.none", "当前没有可取消的“已批准”补货订单。");
        m.put("cancel.head", "已取消您最近的订单。");
        m.put("cancel.orderNo", "• 订单号：%s");
        m.put("cancel.refund", "• 已退款额度：%s");
        m.put("cancel.restored", "• 库存已恢复到仓库节点 %s");
        m.put("cancel.status", "• 状态：%s");
        m.put("cancel.fail", "无法取消订单 %s：%s");
        m.put("summary.none", "您还没有补货订单。试试“补货 10 件 SKU-1001”。");
        m.put("summary.header", "您最近 %s 笔补货订单摘要（按状态：%s）：");
        m.put("summary.line", "• %s —— %s × %s · %s · %s");
        m.put("llm.empty", "我已获取实时数据，请重新描述您的需求以便我执行。");
        m.put("trace.store", "门店“%s”（%s），额度 %s");
        m.put("trace.catalog", "%s 个商品，bulk.discount.rate=%s");
        m.put("trace.orders", "该门店最近 %s 笔补货订单");
        m.put("trace.quote", "已报价 %s x %s = %s");
        m.put("trace.createDup", "幂等重放 → %s（%s x %s，%s）");
        m.put("trace.createOk", "已创建订单 %s（%s x %s，%s）");
        m.put("trace.rejected", "已拒绝：%s");
        m.put("trace.cancelled", "已取消 %s（库存已恢复，额度已退款 %s）");
        m.put("trace.summarized", "已汇总 %s 笔订单");
        m.put("trace.quoteComputed", "已完成报价");
        m.put("trace.created", "已创建订单 %s");
        m.put("trace.cancelledSimple", "已取消 %s");
        m.put("sug.recommend", "推荐最优补货");
        m.put("sug.quote", "报价 10 箱 SKU-1001");
        m.put("sug.order", "下单 6 箱 SKU-1001");
        m.put("sug.analyze", "分析我的额度与当前促销");
        m.put("sug.summary", "汇总最近的订单");
        m.put("sug.cancel", "取消我最近的订单");
        return m;
    }

    private static Map<String, String> zhHk() {
        Map<String, String> m = bundle();
        m.put("lang.name", "繁體中文（粵語）");
        m.put("rec.none", "暫時未搵到可以推薦嘅大宗商品。請先啟動 service-warehouse 再試。");
        m.put("rec.header", "以下係你嘅門市同倉庫即時數據：");
        m.put("rec.store", "• 門市：%s（%s）—— 信用額 %s");
        m.put("rec.promo", "• 現行優惠：bulk.discount.rate = %s（會員 ×%s）");
        m.put("rec.candidate", "• 首選商品：%s —— %s，只剩 %s 件（最低訂量 %s）");
        m.put("rec.reco", "建議：補貨 %s 件 %s，每件約 %s = 總額 %s。");
        m.put("rec.fits", "呢個方案喺你嘅信用額之內 —— 預算大約可以補 %s 件。");
        m.put("rec.tight", "注意：你嘅信用額只夠 %s 件，低過最低訂量 %s。");
        m.put("quote.needSku", "要報價請講清楚 SKU，例如「報價 10 箱 SKU-1001」。可用 SKU：%s。");
        m.put("quote.header", "%s × %s（%s）嘅報價：");
        m.put("quote.list", "• 標價 %s × 會員 ×%s × 優惠 %s = %s/件");
        m.put("quote.total", "• 總額：%s");
        m.put("quote.stock", "• 最低訂量：%s，可用庫存：%s");
        m.put("quote.belowMoq", "⚠ 低過最低訂量 —— 最少要訂 %s 件。");
        m.put("quote.exceed", "⚠ 呢個金額超出你嘅信用額 %s。");
        m.put("quote.within", "✓ 喺信用額 %s 之內。輸入「落單 %s 件 %s」就可以提交。");
        m.put("create.unknownSku", "未知 SKU「%s」。可用 SKU：%s。");
        m.put("create.dupHead", "呢張單之前已經落過（冪等重放）—— 冇重複扣減庫存或信用額。");
        m.put("create.okHead", "補貨訂單已成功提交。");
        m.put("create.orderNo", "• 訂單編號：%s");
        m.put("create.line", "• %s × %s（%s）");
        m.put("create.total", "• 總額：%s");
        m.put("create.status", "• 狀態：%s，由倉庫節點 %s 處理");
        m.put("create.fail", "落唔到呢張單：%s（已回滾，庫存同信用額都冇變動）。");
        m.put("cancel.none", "而家冇可以取消嘅「已批准」補貨訂單。");
        m.put("cancel.head", "已取消你最近嘅訂單。");
        m.put("cancel.orderNo", "• 訂單編號：%s");
        m.put("cancel.refund", "• 已退回信用額：%s");
        m.put("cancel.restored", "• 庫存已還原到倉庫節點 %s");
        m.put("cancel.status", "• 狀態：%s");
        m.put("cancel.fail", "取消唔到訂單 %s：%s");
        m.put("summary.none", "你仲未有補貨訂單。試吓「補貨 10 件 SKU-1001」。");
        m.put("summary.header", "你最近 %s 張補貨訂單摘要（按狀態：%s）：");
        m.put("summary.line", "• %s —— %s × %s · %s · %s");
        m.put("llm.empty", "我已經攞到即時數據，麻煩你再講一次你嘅需求等我執行。");
        m.put("trace.store", "門市「%s」（%s），信用額 %s");
        m.put("trace.catalog", "%s 件商品，bulk.discount.rate=%s");
        m.put("trace.orders", "呢間門市最近 %s 張補貨訂單");
        m.put("trace.quote", "已報價 %s x %s = %s");
        m.put("trace.createDup", "冪等重放 → %s（%s x %s，%s）");
        m.put("trace.createOk", "已建立訂單 %s（%s x %s，%s）");
        m.put("trace.rejected", "已拒絕：%s");
        m.put("trace.cancelled", "已取消 %s（庫存已還原，信用額已退回 %s）");
        m.put("trace.summarized", "已彙總 %s 張訂單");
        m.put("trace.quoteComputed", "已完成報價");
        m.put("trace.created", "已建立訂單 %s");
        m.put("trace.cancelledSimple", "已取消 %s");
        m.put("sug.recommend", "推薦最佳補貨");
        m.put("sug.quote", "報價 10 箱 SKU-1001");
        m.put("sug.order", "落單 6 箱 SKU-1001");
        m.put("sug.analyze", "分析我嘅信用額同現行優惠");
        m.put("sug.summary", "彙總最近嘅訂單");
        m.put("sug.cancel", "取消我最近嘅訂單");
        return m;
    }

    private static Map<String, String> ar() {
        Map<String, String> m = bundle();
        m.put("lang.name", "العربية");
        m.put("rec.none", "لم أجد أي منتجات بالجملة لأوصي بها. شغّل خدمة service-warehouse ثم حاول مجددًا.");
        m.put("rec.header", "قراءة مباشرة لمتجرك والمستودع:");
        m.put("rec.store", "• المتجر: %s (%s) — الرصيد %s");
        m.put("rec.promo", "• العرض الحالي: bulk.discount.rate = %s (الدرجة ×%s)");
        m.put("rec.candidate", "• المرشح الأفضل: %s — %s، بقي %s وحدة فقط (الحد الأدنى %s)");
        m.put("rec.reco", "التوصية: أعد تعبئة %s وحدة من %s بسعر ≈ %s/وحدة = %s. ");
        m.put("rec.fits", "هذا داخل رصيدك — يمكن شراء نحو %s وحدة ضمن الميزانية.");
        m.put("rec.tight", "ملاحظة: رصيدك يكفي %s وحدة فقط، أقل من الحد الأدنى %s.");
        m.put("quote.needSku", "لتسعير طلب إعادة التعبئة، حدّد رمز SKU، مثال: «سعر 10 كراتين من SKU-1001». الرموز المتاحة: %s.");
        m.put("quote.header", "عرض سعر لـ %s × %s (%s):");
        m.put("quote.list", "• السعر الأصلي %s × الدرجة ×%s × العرض %s = %s/وحدة");
        m.put("quote.total", "• الإجمالي: %s");
        m.put("quote.stock", "• الحد الأدنى: %s، المخزون المتاح: %s");
        m.put("quote.belowMoq", "⚠ أقل من الحد الأدنى — أصغر كمية مقبولة هي %s.");
        m.put("quote.exceed", "⚠ هذا يتجاوز رصيدك البالغ %s.");
        m.put("quote.within", "✓ ضمن رصيدك البالغ %s. اكتب «اطلب %s من %s» لتأكيده.");
        m.put("create.unknownSku", "رمز SKU غير معروف «%s». الرموز المتاحة: %s.");
        m.put("create.dupHead", "تم إنشاء هذا الطلب سابقًا (إعادة تكرار آمنة) — لم يتم خصم المخزون أو الرصيد مرة أخرى.");
        m.put("create.okHead", "تم إنشاء طلب إعادة التعبئة بنجاح.");
        m.put("create.orderNo", "• رقم الطلب: %s");
        m.put("create.line", "• %s × %s (%s)");
        m.put("create.total", "• الإجمالي: %s");
        m.put("create.status", "• الحالة: %s، بواسطة عقدة المستودع %s");
        m.put("create.fail", "تعذّر إنشاء الطلب: %s (تم التراجع، ولم يتغير المخزون أو الرصيد).");
        m.put("cancel.none", "لا توجد حاليًا طلبات إعادة تعبئة «معتمدة» لإلغائها.");
        m.put("cancel.head", "تم إلغاء أحدث طلب لك.");
        m.put("cancel.orderNo", "• رقم الطلب: %s");
        m.put("cancel.refund", "• الرصيد المسترد: %s");
        m.put("cancel.restored", "• تم إرجاع المخزون إلى عقدة المستودع %s");
        m.put("cancel.status", "• الحالة: %s");
        m.put("cancel.fail", "تعذّر إلغاء الطلب %s: %s");
        m.put("summary.none", "ليس لديك طلبات إعادة تعبئة بعد. جرّب «أعد تعبئة 10 وحدات من SKU-1001».");
        m.put("summary.header", "ملخص أحدث %s من طلبات إعادة التعبئة (حسب الحالة: %s):");
        m.put("summary.line", "• %s — %s × %s · %s · %s");
        m.put("llm.empty", "لقد جمعت السياق المباشر؛ يُرجى إعادة صياغة طلبك لأتمكن من تنفيذه.");
        m.put("trace.store", "المتجر «%s» (%s)، الرصيد %s");
        m.put("trace.catalog", "%s منتجًا، bulk.discount.rate=%s");
        m.put("trace.orders", "%s طلب إعادة تعبئة حديث لهذا المتجر");
        m.put("trace.quote", "تم التسعير %s x %s = %s");
        m.put("trace.createDup", "إعادة تكرار آمنة ← %s (%s x %s، %s)");
        m.put("trace.createOk", "تم إنشاء الطلب %s (%s x %s، %s)");
        m.put("trace.rejected", "مرفوض: %s");
        m.put("trace.cancelled", "تم إلغاء %s (أُعيد المخزون واستُرد الرصيد %s)");
        m.put("trace.summarized", "تم تلخيص %s طلبًا");
        m.put("trace.quoteComputed", "تم حساب العرض");
        m.put("trace.created", "تم إنشاء الطلب %s");
        m.put("trace.cancelledSimple", "تم إلغاء %s");
        m.put("sug.recommend", "اقترح أفضل إعادة تعبئة");
        m.put("sug.quote", "سعر 10 كراتين من SKU-1001");
        m.put("sug.order", "اطلب 6 كراتين من SKU-1001");
        m.put("sug.analyze", "حلّل رصيدي والعرض الحالي");
        m.put("sug.summary", "لخّص الطلبات الأخيرة");
        m.put("sug.cancel", "ألغِ أحدث طلب لي");
        return m;
    }

    private static Map<String, String> fr() {
        Map<String, String> m = bundle();
        m.put("lang.name", "Français");
        m.put("rec.none", "Je n'ai trouvé aucun produit en gros à recommander. Démarrez service-warehouse puis réessayez.");
        m.put("rec.header", "Lecture en direct de votre boutique et de l'entrepôt :");
        m.put("rec.store", "• Boutique : %s (%s) — crédit %s");
        m.put("rec.promo", "• Promotion active : bulk.discount.rate = %s (palier ×%s)");
        m.put("rec.candidate", "• Meilleur candidat : %s — %s, il ne reste que %s unités (MOQ %s)");
        m.put("rec.reco", "Recommandation : réapprovisionner %s unités de %s à ≈ %s/unité = %s. ");
        m.put("rec.fits", "Cela rentre dans votre crédit — environ %s unités sont abordables dans le budget.");
        m.put("rec.tight", "Remarque : votre crédit ne couvre que %s unités, en dessous du MOQ de %s.");
        m.put("quote.needSku", "Pour chiffrer un réapprovisionnement, indiquez le SKU, par ex. « Devis pour 10 cartons de SKU-1001 ». SKU disponibles : %s.");
        m.put("quote.header", "Devis pour %s × %s (%s) :");
        m.put("quote.list", "• Prix catalogue %s × palier ×%s × promo %s = %s/unité");
        m.put("quote.total", "• Total : %s");
        m.put("quote.stock", "• MOQ : %s, stock disponible : %s");
        m.put("quote.belowMoq", "⚠ Sous le MOQ — la plus petite commande acceptée est %s.");
        m.put("quote.exceed", "⚠ Cela dépasse votre crédit de %s.");
        m.put("quote.within", "✓ Dans votre crédit de %s. Dites « commander %s de %s » pour valider.");
        m.put("create.unknownSku", "SKU inconnu « %s ». SKU disponibles : %s.");
        m.put("create.dupHead", "Cette commande a déjà été passée (rejeu idempotent) — aucun stock ni crédit déduit à nouveau.");
        m.put("create.okHead", "Commande de réapprovisionnement créée avec succès.");
        m.put("create.orderNo", "• N° de commande : %s");
        m.put("create.line", "• %s × %s (%s)");
        m.put("create.total", "• Total : %s");
        m.put("create.status", "• Statut : %s, servi par le nœud d'entrepôt %s");
        m.put("create.fail", "Impossible de passer cette commande : %s (l'opération a été annulée, aucun stock ni crédit modifié).");
        m.put("cancel.none", "Vous n'avez aucune commande de réapprovisionnement APPROVED à annuler pour l'instant.");
        m.put("cancel.head", "Votre dernière commande a été annulée.");
        m.put("cancel.orderNo", "• N° de commande : %s");
        m.put("cancel.refund", "• Crédit remboursé : %s");
        m.put("cancel.restored", "• Stock restauré sur le nœud d'entrepôt %s");
        m.put("cancel.status", "• Statut : %s");
        m.put("cancel.fail", "Impossible d'annuler la commande %s : %s");
        m.put("summary.none", "Vous n'avez pas encore de commande de réapprovisionnement. Essayez « Réapprovisionner 10 unités de SKU-1001 ».");
        m.put("summary.header", "Résumé de vos %s dernières commandes de réapprovisionnement (par statut : %s) :");
        m.put("summary.line", "• %s — %s × %s · %s · %s");
        m.put("llm.empty", "J'ai récupéré le contexte en direct ; reformulez votre demande pour que je puisse agir.");
        m.put("trace.store", "Boutique « %s » (%s), crédit %s");
        m.put("trace.catalog", "%s produit(s), bulk.discount.rate=%s");
        m.put("trace.orders", "%s commande(s) de réapprovisionnement récente(s) pour cette boutique");
        m.put("trace.quote", "Devis %s x %s = %s");
        m.put("trace.createDup", "Rejeu idempotent → %s (%s x %s, %s)");
        m.put("trace.createOk", "Commande créée %s (%s x %s, %s)");
        m.put("trace.rejected", "Refusé : %s");
        m.put("trace.cancelled", "Annulée %s (stock restauré, crédit remboursé %s)");
        m.put("trace.summarized", "%s commandes résumées");
        m.put("trace.quoteComputed", "Devis calculé");
        m.put("trace.created", "Commande créée %s");
        m.put("trace.cancelledSimple", "Annulée %s");
        m.put("sug.recommend", "Recommander le réapprovisionnement optimal");
        m.put("sug.quote", "Devis pour 10 cartons de SKU-1001");
        m.put("sug.order", "Commander 6 cartons de SKU-1001");
        m.put("sug.analyze", "Analyser mon crédit et la promo active");
        m.put("sug.summary", "Résumer les commandes récentes");
        m.put("sug.cancel", "Annuler ma dernière commande");
        return m;
    }

    private static Map<String, String> ko() {
        Map<String, String> m = bundle();
        m.put("lang.name", "한국어");
        m.put("rec.none", "추천할 도매 상품을 찾지 못했습니다. service-warehouse를 실행한 뒤 다시 시도하세요.");
        m.put("rec.header", "매장과 창고의 실시간 정보:");
        m.put("rec.store", "• 매장: %s (%s) — 크레딧 %s");
        m.put("rec.promo", "• 진행 중 프로모션: bulk.discount.rate = %s (등급 ×%s)");
        m.put("rec.candidate", "• 최우선 후보: %s — %s, 재고 %s개만 남음 (최소주문 %s)");
        m.put("rec.reco", "권장: %s %s개를 재입고하세요. 단가 ≈ %s = 합계 %s. ");
        m.put("rec.fits", "크레딧 범위 내입니다 — 예산으로 약 %s개까지 가능합니다.");
        m.put("rec.tight", "참고: 크레딧으로는 %s개만 가능하며, 최소주문 %s개에 못 미칩니다.");
        m.put("quote.needSku", "견적을 받으려면 SKU를 지정하세요. 예: “SKU-1001 10박스 견적”. 사용 가능 SKU: %s.");
        m.put("quote.header", "%s × %s (%s) 견적:");
        m.put("quote.list", "• 정가 %s × 등급 ×%s × 프로모션 %s = %s/개");
        m.put("quote.total", "• 합계: %s");
        m.put("quote.stock", "• 최소주문: %s, 가용 재고: %s");
        m.put("quote.belowMoq", "⚠ 최소주문 미만 — 최소 주문 수량은 %s개입니다.");
        m.put("quote.exceed", "⚠ 크레딧 %s을(를) 초과합니다.");
        m.put("quote.within", "✓ 크레딧 %s 범위 내입니다. “%s %s개 주문”이라고 입력해 진행하세요.");
        m.put("create.unknownSku", "알 수 없는 SKU “%s”. 사용 가능 SKU: %s.");
        m.put("create.dupHead", "이미 생성된 주문입니다(멱등 재생) — 재고나 크레딧이 중복 차감되지 않았습니다.");
        m.put("create.okHead", "재입고 주문이 생성되었습니다.");
        m.put("create.orderNo", "• 주문번호: %s");
        m.put("create.line", "• %s × %s (%s)");
        m.put("create.total", "• 합계: %s");
        m.put("create.status", "• 상태: %s, 창고 노드 %s 처리");
        m.put("create.fail", "주문을 생성하지 못했습니다: %s (롤백되어 재고와 크레딧은 변경되지 않았습니다).");
        m.put("cancel.none", "지금 취소할 수 있는 APPROVED 재입고 주문이 없습니다.");
        m.put("cancel.head", "최근 주문을 취소했습니다.");
        m.put("cancel.orderNo", "• 주문번호: %s");
        m.put("cancel.refund", "• 환불된 크레딧: %s");
        m.put("cancel.restored", "• 재고가 창고 노드 %s로 복원되었습니다");
        m.put("cancel.status", "• 상태: %s");
        m.put("cancel.fail", "주문 %s을(를) 취소하지 못했습니다: %s");
        m.put("summary.none", "아직 재입고 주문이 없습니다. “SKU-1001 10개 재입고”를 시도하세요.");
        m.put("summary.header", "최근 %s건 재입고 주문 요약(상태별: %s):");
        m.put("summary.line", "• %s — %s × %s · %s · %s");
        m.put("llm.empty", "실시간 정보를 수집했습니다. 실행할 수 있도록 요청을 다시 표현해 주세요.");
        m.put("trace.store", "매장 “%s” (%s), 크레딧 %s");
        m.put("trace.catalog", "%s개 상품, bulk.discount.rate=%s");
        m.put("trace.orders", "이 매장의 최근 재입고 주문 %s건");
        m.put("trace.quote", "견적 %s x %s = %s");
        m.put("trace.createDup", "멱등 재생 → %s (%s x %s, %s)");
        m.put("trace.createOk", "주문 생성 %s (%s x %s, %s)");
        m.put("trace.rejected", "거부됨: %s");
        m.put("trace.cancelled", "취소됨 %s (재고 복원, 크레딧 환불 %s)");
        m.put("trace.summarized", "주문 %s건 요약");
        m.put("trace.quoteComputed", "견적 계산 완료");
        m.put("trace.created", "주문 생성 %s");
        m.put("trace.cancelledSimple", "취소됨 %s");
        m.put("sug.recommend", "최적 재입고 추천");
        m.put("sug.quote", "SKU-1001 10박스 견적");
        m.put("sug.order", "SKU-1001 6박스 주문");
        m.put("sug.analyze", "내 크레딧과 프로모션 분석");
        m.put("sug.summary", "최근 주문 요약");
        m.put("sug.cancel", "내 최근 주문 취소");
        return m;
    }

    private static Map<String, String> es() {
        Map<String, String> m = bundle();
        m.put("lang.name", "Español");
        m.put("rec.none", "No encontré productos al por mayor para recomendar. Inicia service-warehouse e inténtalo de nuevo.");
        m.put("rec.header", "Lectura en vivo de tu tienda y el almacén:");
        m.put("rec.store", "• Tienda: %s (%s) — crédito %s");
        m.put("rec.promo", "• Promoción activa: bulk.discount.rate = %s (nivel ×%s)");
        m.put("rec.candidate", "• Mejor candidato: %s — %s, solo quedan %s unidades (MOQ %s)");
        m.put("rec.reco", "Recomendación: reabastece %s unidades de %s a ≈ %s/unidad = %s. ");
        m.put("rec.fits", "Entra en tu crédito — caben unas %s unidades dentro del presupuesto.");
        m.put("rec.tight", "Nota: tu crédito solo cubre %s unidades, por debajo del MOQ de %s.");
        m.put("quote.needSku", "Para cotizar un reabastecimiento, indica el SKU, p. ej. «Cotiza 10 cajas de SKU-1001». SKU disponibles: %s.");
        m.put("quote.header", "Cotización de %s × %s (%s):");
        m.put("quote.list", "• Precio de lista %s × nivel ×%s × promo %s = %s/unidad");
        m.put("quote.total", "• Total: %s");
        m.put("quote.stock", "• MOQ: %s, stock disponible: %s");
        m.put("quote.belowMoq", "⚠ Por debajo del MOQ — el pedido mínimo aceptable es %s.");
        m.put("quote.exceed", "⚠ Esto supera tu crédito de %s.");
        m.put("quote.within", "✓ Dentro de tu crédito de %s. Di «pide %s de %s» para realizarlo.");
        m.put("create.unknownSku", "SKU desconocido «%s». SKU disponibles: %s.");
        m.put("create.dupHead", "Ese pedido ya se había realizado (reintento idempotente) — no se volvió a descontar stock ni crédito.");
        m.put("create.okHead", "Pedido de reabastecimiento creado correctamente.");
        m.put("create.orderNo", "• N.º de pedido: %s");
        m.put("create.line", "• %s × %s (%s)");
        m.put("create.total", "• Total: %s");
        m.put("create.status", "• Estado: %s, atendido por el nodo de almacén %s");
        m.put("create.fail", "No pude realizar ese pedido: %s (se revirtió, no se movió stock ni crédito).");
        m.put("cancel.none", "No tienes pedidos de reabastecimiento APPROVED para cancelar ahora mismo.");
        m.put("cancel.head", "Se canceló tu pedido más reciente.");
        m.put("cancel.orderNo", "• N.º de pedido: %s");
        m.put("cancel.refund", "• Crédito reembolsado: %s");
        m.put("cancel.restored", "• Stock restaurado en el nodo de almacén %s");
        m.put("cancel.status", "• Estado: %s");
        m.put("cancel.fail", "No pude cancelar el pedido %s: %s");
        m.put("summary.none", "Aún no tienes pedidos de reabastecimiento. Prueba «Reabastece 10 unidades de SKU-1001».");
        m.put("summary.header", "Resumen de tus %s pedidos de reabastecimiento más recientes (por estado: %s):");
        m.put("summary.line", "• %s — %s × %s · %s · %s");
        m.put("llm.empty", "Ya reuní el contexto en vivo; reformula tu solicitud para poder actuar.");
        m.put("trace.store", "Tienda «%s» (%s), crédito %s");
        m.put("trace.catalog", "%s producto(s), bulk.discount.rate=%s");
        m.put("trace.orders", "%s pedido(s) de reabastecimiento recientes de esta tienda");
        m.put("trace.quote", "Cotizado %s x %s = %s");
        m.put("trace.createDup", "Reintento idempotente → %s (%s x %s, %s)");
        m.put("trace.createOk", "Pedido creado %s (%s x %s, %s)");
        m.put("trace.rejected", "Rechazado: %s");
        m.put("trace.cancelled", "Cancelado %s (stock restaurado, crédito reembolsado %s)");
        m.put("trace.summarized", "%s pedidos resumidos");
        m.put("trace.quoteComputed", "Cotización calculada");
        m.put("trace.created", "Pedido creado %s");
        m.put("trace.cancelledSimple", "Cancelado %s");
        m.put("sug.recommend", "Recomendar el reabastecimiento óptimo");
        m.put("sug.quote", "Cotiza 10 cajas de SKU-1001");
        m.put("sug.order", "Pide 6 cajas de SKU-1001");
        m.put("sug.analyze", "Analiza mi crédito y la promo activa");
        m.put("sug.summary", "Resume los pedidos recientes");
        m.put("sug.cancel", "Cancela mi pedido más reciente");
        return m;
    }
}
