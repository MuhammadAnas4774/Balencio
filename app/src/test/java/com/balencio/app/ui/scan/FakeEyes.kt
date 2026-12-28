package com.balencio.app.ui.scan

import com.balencio.app.data.slip.SlipBox
import com.balencio.app.data.slip.SlipPage

/** Stands in for the real reader, which only works on a phone. [see] gets the way up the picture is held. */
class FakeEyes(private val see: (turn: Int) -> SlipPage = { SlipPage(emptyList(), emptyList()) }) : SlipEyes {
    override suspend fun look(picture: SlipPicture, area: SlipBox?) = see(picture.turn)
    override fun close() = Unit
}
