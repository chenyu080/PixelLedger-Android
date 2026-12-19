package com.pocketledger.app.ocr

import com.pocketledger.app.data.TransactionEntity
import java.util.Locale

/**
 * Offline rule engine for filtering bank-card transfers, internal wallet transfers,
 * Huabei/credit repayments, closed/failed records, and custom user keywords,
 * plus suggesting default categories from local merchant keywords.
 */
object BillTransferFilter {

    private val closedOrFailedKeywords = listOf(
        "交易关闭",
        "支付失败",
        "已撤销",
        "已关闭",
        "订单取消",
        "已取消"
    )

    private val huabeiAndCreditKeywords = listOf(
        "花呗还款",
        "花呗-自动还款",
        "花呗-主动还款",
        "花呗-提前还款",
        "花呗账单还款",
        "花呗分期还款",
        "蚂蚁花呗还款",
        "借呗还款",
        "借呗-自动还款",
        "信用卡还款",
        "白条还款",
        "亲情卡还款",
        "还款-花呗",
        "还款-蚂蚁花呗",
        "还款-信用卡"
    )

    private val huabeiOrCreditRepayRegex = Regex(
        """(花呗|蚂蚁花呗|借呗|信用卡|白条|亲情卡|分期乐).*?(还款|自动扣款|账单还)|(还款|自动扣款).*?(花呗|蚂蚁花呗|借呗|信用卡|白条|亲情卡)"""
    )

    private val bankCardTransferKeywords = listOf(
        "零钱提现",
        "提现到银行卡",
        "提现至银行",
        "提现-",
        "银行卡提现",
        "零钱充值",
        "充值-来自",
        "银行卡充值",
        "余额充值",
        "充值到零钱",
        "充值到余额",
        "转入银行卡",
        "转出到银行卡",
        "转出至银行卡",
        "银行卡转入",
        "银行卡转出",
        "转账到银行卡",
        "向银行卡转账",
        "从银行卡转入",
        "提现至"
    )

    private val bankNameOrCardRegex = Regex(
        """(提现|充值|转入|转出).*?(银行|储蓄卡|借记卡|\(\d{4}\))|(银行|储蓄卡|借记卡).*?(转入|转出|充值|提现)"""
    )

    private val walletMutualKeywords = listOf(
        "余额宝-自动转入",
        "余额宝转入",
        "余额宝转出",
        "转入余额宝",
        "余额宝-转出",
        "零钱通转入",
        "零钱通转出",
        "转入零钱通",
        "转出到零钱",
        "零钱通-",
        "网商银行转入",
        "网商银行转出"
    )

    private val walletMutualRegex = Regex(
        """(余额宝|零钱通|网商银行).*?(转入|转出|充值|提现|收益发放转入)|(转入|转出).*?(余额宝|零钱通|网商银行)"""
    )

    fun classifyFilterReason(
        description: String,
        extraContext: String = "",
        config: BillFilterConfig = BillFilterConfig()
    ): FilterReason? {
        val descNorm = normalizeForMatch(description)
        val extraNorm = normalizeForMatch(extraContext)
        val combined = "$descNorm $extraNorm".trim()

        if (config.filterClosedOrFailed && closedOrFailedKeywords.any { combined.contains(it) }) {
            return FilterReason.CLOSED_OR_FAILED
        }

        if (config.filterHuabeiAndCreditRepay && (
                huabeiAndCreditKeywords.any { combined.contains(it) } ||
                    huabeiOrCreditRepayRegex.containsMatchIn(descNorm) ||
                    huabeiOrCreditRepayRegex.containsMatchIn(extraNorm)
                )
        ) {
            return FilterReason.HUABEI_CREDIT_REPAY
        }

        if (config.filterBankCardTransfer && (
                bankCardTransferKeywords.any { combined.contains(it) } ||
                    bankNameOrCardRegex.containsMatchIn(descNorm) ||
                    ((descNorm == "提现" || descNorm == "充值") &&
                        (extraNorm.contains("银行") || extraNorm.contains("卡") || extraNorm.contains("余额") || extraNorm.contains("零钱")))
                )
        ) {
            return FilterReason.BANK_CARD_TRANSFER
        }

        if (config.filterWalletMutualTransfer && (
                walletMutualKeywords.any { combined.contains(it) } ||
                    walletMutualRegex.containsMatchIn(descNorm)
                )
        ) {
            return FilterReason.WALLET_MUTUAL_TRANSFER
        }

        if (config.customKeywords.isNotEmpty()) {
            val hitCustom = config.customKeywords.any { rawKw ->
                val kw = normalizeForMatch(rawKw)
                kw.isNotEmpty() && combined.contains(kw)
            }
            if (hitCustom) {
                return FilterReason.CUSTOM_KEYWORD
            }
        }

        return null
    }

    private val expenseKeywordRules: List<Pair<String, List<String>>> = listOf(
        "餐饮" to listOf(
            "餐饮美食", "外卖", "美团", "饿了么", "肯德基", "麦当劳", "kfc", "星巴克", "瑞幸",
            "霸王茶姬", "喜茶", "奈雪", "蜜雪冰城", "茶百道", "古茗", "沪上阿姨", "库迪",
            "咖啡", "奶茶", "火锅", "烧烤", "米线", "麻辣烫", "面馆", "食堂", "餐厅", "饭店",
            "早餐", "午餐", "晚餐", "夜宵", "小吃", "面包", "蛋糕", "甜品", "牛肉", "饺子"
        ),
        "交通" to listOf(
            "交通出行", "地铁", "公交", "打车", "滴滴", "高德", "花小猪", "出租车", "网约车",
            "快车", "专车", "顺风车", "车费", "乘车", "打的",
            "高铁", "铁路", "12306", "火车", "机票", "航空", "加油", "中石化", "中石油",
            "停车", "高速", "etc", "单车", "哈啰", "青桔", "骑行", "出行", "通卡"
        ),
        "购物" to listOf(
            "服饰装扮", "数码电器", "淘宝", "天猫", "京东", "拼多多", "唯品会", "得物", "闲鱼",
            "抖音电商", "快手小店", "优衣库", "小米", "apple", "苹果", "服饰", "鞋", "箱包",
            "化妆品", "护肤", "超市", "大润发", "沃尔玛", "山姆", "盒马", "永辉", "百货", "商场"
        ),
        "日用" to listOf(
            "日用百货", "生活服务", "便利店", "7-11", "711", "全家", "罗森", "美宜佳", "话费",
            "充值中心", "中国移动", "中国联通", "中国电信", "流量", "快递", "菜鸟", "顺丰",
            "中通", "圆通", "韵达", "理发", "洗衣", "纸巾", "日用品", "百货店"
        ),
        "居住" to listOf(
            "住房物业", "房租", "租金", "水费", "电费", "燃气", "煤气", "物业", "宽带",
            "供暖", "宿舍", "住宿", "酒店", "民宿", "公寓"
        ),
        "医疗" to listOf(
            "医疗健康", "医院", "诊所", "药房", "药店", "大药房", "门诊", "体检", "牙科",
            "口腔", "挂号", "医药", "医保"
        ),
        "学习" to listOf(
            "文教", "书店", "图书", "书籍", "教材", "打印", "复印", "文具", "课程", "网课",
            "培训", "报名费", "考试", "知网", "wps", "学校", "校园"
        ),
        "娱乐" to listOf(
            "文教娱乐", "运动户外", "电影", "影城", "淘票票", "猫眼", "网易云", "qq音乐",
            "腾讯视频", "爱奇艺", "优酷", "b站", "bilibili", "游戏", "steam", "腾讯充值",
            "健身", "ktv", "密室", "旅游", "门票", "演出", "会员"
        ),
        "社交" to listOf(
            "转账红包", "微信红包", "红包", "转账", "礼物", "鲜花", "请客", "aa", "聚餐",
            "随份子", "亲属卡"
        )
    )

    private val incomeKeywordRules: List<Pair<String, List<String>>> = listOf(
        "退款" to listOf("退款", "退回", "理赔", "赔付", "售后"),
        "红包" to listOf("红包", "微信红包", "转账红包", "拜年", "礼金"),
        "工资" to listOf("工资", "薪资", "发薪", "薪酬", "奖金", "补贴"),
        "兼职" to listOf("兼职", "劳务", "稿费", "外快"),
        "奖学金" to listOf("奖学金", "助学金"),
        "理财" to listOf("理财", "收益", "分红", "利息", "基金", "返现"),
        "生活费" to listOf("生活费", "家人", "爸爸", "妈妈", "父亲", "母亲")
    )

    fun suggestCategory(
        description: String,
        type: String,
        availableCategories: List<String>,
        platformHint: String = ""
    ): String {
        val text = normalizeForMatch("$description $platformHint")
        val rules = if (type == TransactionEntity.TYPE_EXPENSE) expenseKeywordRules else incomeKeywordRules

        for ((canonical, keywords) in rules) {
            if (keywords.any { text.contains(it) }) {
                val matched = resolveAvailableCategory(canonical, availableCategories)
                if (matched != null) return matched
            }
        }

        val fallbackOther = resolveAvailableCategory("其他", availableCategories)
        return fallbackOther ?: availableCategories.firstOrNull().orEmpty().ifBlank { "其他" }
    }

    private fun resolveAvailableCategory(canonical: String, availableCategories: List<String>): String? {
        availableCategories.firstOrNull { it == canonical }?.let { return it }
        return availableCategories.firstOrNull { cat ->
            cat.contains(canonical) || canonical.contains(cat)
        }
    }

    private fun normalizeForMatch(raw: String): String {
        return raw.lowercase(Locale.ROOT)
            .replace("（", "(")
            .replace("）", ")")
            .replace("：", ":")
            .replace(Regex("""\s+"""), " ")
            .trim()
    }
}
