package flagent.frontend.components

import androidx.compose.runtime.Composable
import org.jetbrains.compose.web.css.height
import org.jetbrains.compose.web.css.px
import org.jetbrains.compose.web.css.width
import org.jetbrains.compose.web.dom.Img

@Composable
fun FlagentMark(size: Int = 32) {
    Img(src = "/flagent-icon.svg", alt = "Flagent") {
        attr("width", size.toString())
        attr("height", size.toString())
        style {
            width(size.px)
            height(size.px)
            property("object-fit", "contain")
            property("display", "block")
            property("flex-shrink", "0")
        }
    }
}
