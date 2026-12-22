plugins {
    id("dev.kikugie.stonecutter")
}
stonecutter active "2.0-forge"

stonecutter parameters {
    val split = node.metadata.project.split("-")
    val lPVersion = split[0]
    targets["lp"] = lPVersion

    val loader = split[1]
    listOf("forge", "neoforge").forEach {
        constants[it] = loader == it
    }
}