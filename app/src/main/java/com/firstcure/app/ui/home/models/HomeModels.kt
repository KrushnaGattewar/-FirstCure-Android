package com.firstcure.app.ui.home.models

data class CancerTypeItem(
    val name: String,
    val description: String,
    val colorRes: Int,
    val classification: String
)

data class PrecautionItem(
    val title: String,
    val description: String
)
