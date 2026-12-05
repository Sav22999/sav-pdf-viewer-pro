package com.saverio.pdfviewer.ui

import android.content.Context
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.saverio.pdfviewer.R

/**
 * Small "action sheet": a bottom sheet listing mutually exclusive options,
 * with a check mark next to the currently selected one. Tapping an option
 * dismisses the sheet and reports the chosen index.
 */
object OptionsBottomSheet {

    fun show(
        context: Context,
        title: String,
        options: List<String>,
        selectedIndex: Int,
        onSelected: (Int) -> Unit
    ): BottomSheetDialog {
        val dialog = BottomSheetDialog(context)
        val inflater = LayoutInflater.from(context)
        val view = inflater.inflate(R.layout.bottom_sheet_options, null)
        view.findViewById<TextView>(R.id.textOptionsTitle).text = title

        val container: LinearLayout = view.findViewById(R.id.containerOptions)
        options.forEachIndexed { index, label ->
            val item = inflater.inflate(R.layout.bottom_sheet_option_item, container, false)
            val isSelected = index == selectedIndex
            item.findViewById<TextView>(R.id.textOptionLabel).text = label
            item.findViewById<ImageView>(R.id.imageOptionSelected).visibility =
                if (isSelected) View.VISIBLE else View.INVISIBLE
            val foreground: View = item.findViewById(R.id.optionItemForeground)
            foreground.isSelected = isSelected
            foreground.contentDescription = if (isSelected) {
                context.getString(R.string.option_selected_content_description, label)
            } else {
                label
            }
            foreground.setOnClickListener {
                dialog.dismiss()
                if (!isSelected) onSelected(index)
            }
            container.addView(item)
        }

        dialog.setContentView(view)
        dialog.behavior.skipCollapsed = true
        dialog.behavior.state = com.google.android.material.bottomsheet.BottomSheetBehavior.STATE_EXPANDED
        dialog.setOnShowListener {
            // Edge-to-edge the container is padded for the system bars: paint it
            // like the sheet instead of the default white background.
            dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
                ?.setBackgroundResource(R.drawable.border_bottomsheet)
        }
        dialog.dismissWithAnimation = true
        dialog.setCancelable(true)
        dialog.show()
        return dialog
    }
}
