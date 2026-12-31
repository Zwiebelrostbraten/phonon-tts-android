package ai.gradium.phonon.tts

import java.util.Locale

data class ModelFile(
    val name: String,
    val size: Long,
    val hash: String,
    val gitBlob: Boolean = false,
    val lfsPointer: Boolean = false,
)

data class DownloadModel(
    val id: String,
    val languages: List<String>,
    val label: Int,
    val repo: String,
    val revision: String,
    val gated: Boolean,
    val files: List<ModelFile>,
) {
    val total get() = files.sumOf { it.size }
    val page get() = "https://huggingface.co/$repo"
}

internal object CatalogFilter {
    fun matches(
        model: DownloadModel,
        label: String,
        query: String,
        displayLocale: Locale = Locale.getDefault(),
    ): Boolean {
        val tokens = query.trim().lowercase(displayLocale).split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return true
        val license = if (model.gated) "cc-by-nc 4.0" else "apache 2.0"
        val haystack = buildString {
            append(label.lowercase(displayLocale)).append(' ')
            append(model.id.lowercase(Locale.ROOT)).append(' ')
            append(license).append(' ')
            for (code in model.languages) {
                val tag = Locale.forLanguageTag(code)
                append(code.lowercase(Locale.ROOT)).append(' ')
                append(tag.getDisplayLanguage(displayLocale).lowercase(displayLocale)).append(' ')
                append(tag.getDisplayLanguage(Locale.ENGLISH).lowercase(Locale.ENGLISH)).append(' ')
                append(tag.getDisplayLanguage(tag).lowercase(tag)).append(' ')
            }
        }
        return tokens.all { it in haystack }
    }
}

object ModelCatalog {
    private val positions by lazy { all.mapIndexed { index, model -> model.id to index }.toMap() }
    fun displayOrder(entries: List<Model.Entry>) = entries.sortedBy { positions[it.catalog?.id] ?: Int.MAX_VALUE }

    fun pageFor(id: String?): String? = all.firstOrNull { it.id == id }?.page
    val all = listOf(
        DownloadModel("phonon-31m-en", listOf("en"), R.string.english_free, "gradium/phonon-31m-en", "92741c5b07d085ff840e26fea8ce43110b87852f", false, listOf(
            ModelFile("config.json", 4634, "11cfeb2513febe31358a8ff942093e0b2c28710a", true),
            ModelFile("tokenizer.json", 277967, "70d39980cb2154bd364dbed8424b1343923a03e2", true),
            ModelFile("model.q8.gguf", 64512352, "a7d9aad2cd6dc66473f24a08bc6d2939030ef4d751ef82349361fbef3272dbae", false),
            ModelFile("default-voice.safetensors", 256136, "dc537478eaadc1a5257fcda2e3501ab81e14c111a5d95a5838f350db2afd0f1a", false),
        )),
        DownloadModel("phonon-40m-en", listOf("en"), R.string.english_40m, "gradium/phonon-40m-en", "cc738b7e4d182c2ba1bafb8062aa4846af000637", true, listOf(
            ModelFile("config.json", 4634, "f6852aa041b306de1f34bbe6dc38f17073cc332e", true),
            ModelFile("tokenizer.json", 277967, "70d39980cb2154bd364dbed8424b1343923a03e2", true),
            ModelFile("model.q8.gguf", 74553568, "f6acc8f43cb296be31341b4428a6f01b6402659cd0039b624c4aea224936cf95", false),
            ModelFile("default-voice.safetensors", 256136, "dc537478eaadc1a5257fcda2e3501ab81e14c111a5d95a5838f350db2afd0f1a", false),
        )),
        DownloadModel("phonon-40m-de", listOf("de"), R.string.german, "gradium/phonon-40m-de", "79cfc7b47fcfc0b666657b981eb366415023a862", true, listOf(
            ModelFile("config.json", 4634, "1a2d919878f37c9bc0578ef19f9d19c29762cb24", true),
            ModelFile("tokenizer.json", 278111, "72c0dcacaa598164a35a3d5b9918865342dbb955", true),
            ModelFile("model.q8.gguf", 74553568, "f8680286808bccc1a158a4ba5a2a143b17542f84023f4b7ef9f26bd0e1d08cb4", false),
            ModelFile("default-voice.safetensors", 256136, "b645c79148a02f6cd2ef7a6b3658373166e19a9a1c49fb81408be5d79667e6cb", false),
        )),
        DownloadModel("phonon-40m-fr", listOf("fr"), R.string.french, "gradium/phonon-40m-fr", "d91086970206b88efd2c88ca971d0628b5968f0f", true, listOf(
            ModelFile("config.json", 4634, "0e6e5d28c65e6617e31d245941a181b3b24b6ca4", true),
            ModelFile("tokenizer.json", 277749, "e2d7bebf27916234f26883ad8e55c5219d0ae148", true),
            ModelFile("model.q8.gguf", 74553568, "e56a68900c0b3883a81e66f2506167f2e48ba7bdd3ce36b5195e24009d484dcb", false),
            ModelFile("default-voice.safetensors", 256136, "a8c97074fdb4044fc8da2873bdccd8b2a64beeedab859d241d5fc11c0c400aad", false),
        )),
        DownloadModel("phonon-40m-es", listOf("es"), R.string.spanish, "gradium/phonon-40m-es", "f0d2f39c9b58ad4c19a189e3ba989ee4df393cc5", true, listOf(
            ModelFile("config.json", 4634, "eb971fe8e5150119e927209dcbba5a7124f58a68", true),
            ModelFile("tokenizer.json", 278837, "731a051ef2b816bf148443f6f18056fecbdafad7", true),
            ModelFile("model.q8.gguf", 74553568, "b90d5897e5e663c56a8975a8b2d6f7db557b9bad59ad82a82361ac56614c2a5c", false),
            ModelFile("default-voice.safetensors", 256136, "25c6df91a261bcb96d9e5152c9b0988398859c0e6f4ee5f08dd577fd3bd0300d", false),
        )),
        DownloadModel("phonon-40m-pt", listOf("pt"), R.string.portuguese, "gradium/phonon-40m-pt", "7e7c4f7ba700f466641fbda9d9c048e3aee0c8f2", true, listOf(
            ModelFile("config.json", 4634, "b45c9e49061f36c362e69aaf94fbd3be8bc5e63c", true),
            ModelFile("tokenizer.json", 279034, "d24831c796c012ecb6f013e0d4d5292b23c20d40", true),
            ModelFile("model.q8.gguf", 74553568, "e1ab3d6a1a6835ab73ac1fc1b326c9a8238292c101d2050296413ab30dba7681", false),
            ModelFile("default-voice.safetensors", 256136, "dc537478eaadc1a5257fcda2e3501ab81e14c111a5d95a5838f350db2afd0f1a", false),
        )),
        DownloadModel("phonon-40m-multilingual", listOf("en","de","fr","es","pt"), R.string.multilingual, "gradium/phonon-40m-multilingual", "1537ce46c64f42903e0d608b132ccb073dac46d2", true, listOf(
            ModelFile("config.json", 4674, "5ddd955511e851a1f8c744ac23b69eb6000565d5", true),
            ModelFile("tokenizer.json", 277749, "e2d7bebf27916234f26883ad8e55c5219d0ae148", true),
            ModelFile("model.q8.gguf", 74553568, "96fa067813244e0c6c5997b98ec2596b65ec8574b14916b48e97db056ff97e27", false),
            ModelFile("default-voice.safetensors", 256136, "dc537478eaadc1a5257fcda2e3501ab81e14c111a5d95a5838f350db2afd0f1a", false),
        )),
        DownloadModel("phonon-40m-hi", listOf("hi"), R.string.hindi, "gradium/phonon-40m-hi", "bca09534eb973fcacf087f67cab8e8400eba7451", true, listOf(
            ModelFile("config.json", 4241, "a9152e8298e57ebc3a00973d1424aff0b5e74699", true),
            ModelFile("tokenizer.json", 295103, "0fed58be9ddb3c1b430d6d0d9dd1f8bca6bc982f", true),
            ModelFile("model.q8.gguf", 74553568, "613c437280fe861a36ee999d05ce90b2061d6652", false, true),
            ModelFile("default-voice.safetensors", 256136, "0d3910387fdbdaa915bf2bfabf96a405b1a1c4b4", false, true),
        )),
        DownloadModel("phonon-40m-ar", listOf("ar"), R.string.arabic, "gradium/phonon-40m-ar", "ca178996b704fe683460e475b7bdc4e409381382", true, listOf(
            ModelFile("config.json", 4241, "36ab08c3e46e4732980dece8ad40c074f3fff0fc", true),
            ModelFile("tokenizer.json", 285221, "82f0682f7cfa594660d7fd86ca9c635b05f2b572", true),
            ModelFile("model.q8.gguf", 74553568, "02d591b154d5d092b1a47af16d1334885747b246", false, true),
            ModelFile("default-voice.safetensors", 256136, "3865bbfff6aeec82b5191f9d49fe0f61b3a11287", false, true),
        )),
        DownloadModel("phonon-40m-nl", listOf("nl"), R.string.dutch, "gradium/phonon-40m-nl", "327dae12de9b8e6669f9a78ef0df08f13dc55b1d", true, listOf(
            ModelFile("config.json", 4241, "c6fe0318dc732f7c255b2b95437d68fdedf85e15", true),
            ModelFile("tokenizer.json", 277918, "1dfdf63675f2b4e23db823fb59efa55838bf4706", true),
            ModelFile("model.q8.gguf", 74553568, "864457edb296a8a75b01b9d8a59f908354062eb9", false, true),
            ModelFile("default-voice.safetensors", 256136, "4e794d4ad8793121bb911532e834e9e30547be78", false, true),
        )),
        DownloadModel("phonon-40m-fi", listOf("fi"), R.string.finnish, "gradium/phonon-40m-fi", "a824fb0974ccd069372022d154ce69c21835717c", true, listOf(
            ModelFile("config.json", 4241, "0953713e824f0035c5047ec8444be5957e0a7535", true),
            ModelFile("tokenizer.json", 278854, "418778c6981f2392fc1acab3e875fc4b43315643", true),
            ModelFile("model.q8.gguf", 74553568, "51edb801e6b6b7bcdd5e808666bc5e2365056bd6", false, true),
            ModelFile("default-voice.safetensors", 256136, "a1cc2066e0c87b96d480235b7dc74f608ea9b2a8", false, true),
        )),
        DownloadModel("phonon-40m-it", listOf("it"), R.string.italian, "gradium/phonon-40m-it", "8dee8696bdeb7e7df54792e656e9ae7c00ad1ea9", true, listOf(
            ModelFile("config.json", 4241, "5a1a85eea733a54eb08159b64bdd7a71ef3be6ea", true),
            ModelFile("tokenizer.json", 278330, "645f1937d2ebdf488f86a52eb7b2816b32025aab", true),
            ModelFile("model.q8.gguf", 74553568, "824c205f011629403c267bf5a210a2bc3dfd45c3", false, true),
            ModelFile("default-voice.safetensors", 256136, "9784dd3d9234d49abd734f4adafc5a33910760ed", false, true),
        )),
        DownloadModel("phonon-40m-ja", listOf("ja"), R.string.japanese, "gradium/phonon-40m-ja", "3836dd92b398740fa098b4f1339adb057fa64a4a", true, listOf(
            ModelFile("config.json", 4241, "b160fd49b31d753bd89ecb40f422b025197187d0", true),
            ModelFile("tokenizer.json", 274199, "62325a1d11dc01a66feab5352bc1f96573662f2c", true),
            ModelFile("model.q8.gguf", 74553568, "c84478e9e36f9e48e6aba4799fc4f60297e13484", false, true),
            ModelFile("default-voice.safetensors", 256136, "dcef8477c7763c6195b6b929f4568d394e5324ff", false, true),
        )),
        DownloadModel("phonon-40m-ko", listOf("ko"), R.string.korean, "gradium/phonon-40m-ko", "465cbb073b089036a411a2b4884be569ef59cc3d", true, listOf(
            ModelFile("config.json", 4241, "b71ec4ed93696461d3f1c9453d821cc1a8a5ff5f", true),
            ModelFile("tokenizer.json", 276637, "d7b7e3bd0471f444612e18b0d137d0fa62b8b836", true),
            ModelFile("model.q8.gguf", 74553568, "180d7b5482a8f1c5e69c6bee76ff36533f6af0f3", false, true),
            ModelFile("default-voice.safetensors", 256136, "4e88eee0177387b531a60f6adcf8ca1b62cd91f0", false, true),
        )),
        DownloadModel("phonon-40m-no", listOf("no"), R.string.norwegian, "gradium/phonon-40m-no", "af20d77ddb926d808a064c09ad560b8dd493f4e5", true, listOf(
            ModelFile("config.json", 4240, "2606cd2f5bf5a84c1fc4b560d8ed930372d0a8e7", true),
            ModelFile("tokenizer.json", 278225, "8c25d6c62bbf7872176f08e8e05e7298509e7863", true),
            ModelFile("model.q8.gguf", 74553568, "2dac3145ef8a60bf94bf805edc35dc3212ed7fa1", false, true),
            ModelFile("default-voice.safetensors", 256136, "ae3c3e3bd91b3c41d0c820a667c6f850270df3a3", false, true),
        )),
        DownloadModel("phonon-40m-pl", listOf("pl"), R.string.polish, "gradium/phonon-40m-pl", "e8c97ceb00e15e1273849ed1e2114c0950409baf", true, listOf(
            ModelFile("config.json", 4241, "6f34c50853ec345505acd7f298801f4e1d231bd1", true),
            ModelFile("tokenizer.json", 278753, "d5b469fa4547448ed34fb8577c9bb3061959d5a1", true),
            ModelFile("model.q8.gguf", 74553568, "86af34f0f817797e00a25191a8fced37ee839ac3", false, true),
            ModelFile("default-voice.safetensors", 256136, "a6892e053540308cbbc827b3715c9c8cc47b4237", false, true),
        )),
        DownloadModel("phonon-40m-sv", listOf("sv"), R.string.swedish, "gradium/phonon-40m-sv", "0aa0272c5c36c98f82abe4c7019a76b5cd9296bd", true, listOf(
            ModelFile("config.json", 4241, "037299c82f8e2169754a0b4ee16058e3b4421546", true),
            ModelFile("tokenizer.json", 278374, "be0773449b095bc48bd908808cb106eeadf311ed", true),
            ModelFile("model.q8.gguf", 74553568, "1502942bfd4ae80774c9b1b26fd478a4ba3490cb", false, true),
            ModelFile("default-voice.safetensors", 256136, "b7117edaa061ca0527631c16c8e89c8b942f5224", false, true),
        )),
    )
}
