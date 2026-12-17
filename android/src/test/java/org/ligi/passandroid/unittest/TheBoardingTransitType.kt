package org.ligi.passandroid.unittest

import org.assertj.core.api.Assertions.assertThat
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.ligi.passandroid.model.pass.BoardingTransitType
import org.ligi.passandroid.model.pass.PassType

class TheBoardingTransitType {

    @get:Rule
    val temporaryFolder = TemporaryFolder()

    @Test
    fun chosenTransitTypeIsStoredWithThePass() {
        val directory = TestPassDirectory(temporaryFolder.newFolder())
        val pass = TestPassDirectory.pass("boarding", "Flight home").apply {
            type = PassType.BOARDING
            boardingTransitType = BoardingTransitType.TRAIN
        }
        directory.newStore().save(pass)

        val reread = directory.newStore().getPass(pass.id)

        assertThat(reread?.boardingTransitType).isEqualTo(BoardingTransitType.TRAIN)
    }
}
