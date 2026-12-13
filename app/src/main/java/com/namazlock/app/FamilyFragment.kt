package com.namazlock.app

import android.content.Intent
import android.widget.LinearLayout
import androidx.appcompat.app.AppCompatActivity

class FamilyFragment : BaseFragment() {
    override val title = "Family"
    override fun subtitle() = "Pray together. See who is leading."

    override fun build(root: LinearLayout) {
        val c = requireContext()
        // your own card: works without internet
        root.addView(c.heroCard(
            LinearLayout(c).apply { gravity = android.view.Gravity.CENTER_VERTICAL
                addView(c.avatar(Store.displayName, 52))
                addView(LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; setPadding(c.dp(14), 0, 0, 0)
                    addView(c.text(Store.displayName, 20f, C.TEXT, true)); addView(c.text("${Game.total()} ${Game.unit}  |  ${Game.streak()}-day streak", 13f, C.ACCENT)) }) },
            c.button("Share my progress") {
                startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,
                    "${Store.displayName} on Namaz Lock: ${Game.total()} ${Game.unit}, ${Game.streak()}-day streak, ${Game.totalPrayers()} prayers. Join me and pray on time!"), "Share")) }
                .apply { (layoutParams as LinearLayout.LayoutParams).topMargin = c.dp(12) }))
        Family.addCard(requireActivity() as AppCompatActivity, root) { refresh() }
        val code = Family.code
        if (code != null) root.addView(c.button("Invite family") {
            startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_TEXT, "Join my family on Namaz Lock. Family code: $code"), "Invite family")) })
    }
}
