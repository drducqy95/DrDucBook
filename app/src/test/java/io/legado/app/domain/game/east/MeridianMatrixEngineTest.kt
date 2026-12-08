package io.legado.app.domain.game.east

import io.legado.app.domain.game.east.engine.MeridianMatrixEngine
import io.legado.app.domain.game.east.model.AcupointState
import io.legado.app.domain.game.east.model.EastBranch
import io.legado.app.domain.game.east.model.MeridianMatrix
import org.junit.Assert.*
import org.junit.Test

class MeridianMatrixEngineTest {

    @Test
    fun testCirculateQi_cleansesImpurityAndUnlocks() {
        val matrix = MeridianMatrix()

        // Khí Hải ban đầu là IMPURITY_CLOGGED
        assertEquals(AcupointState.IMPURITY_CLOGGED, matrix.acupoints["KHI_HAI"]?.state)

        // Bơm 60 chân khí (yêu cầu 50) -> Phải chuyển thành UNLOCKED
        val (matrixAfterKhiHai, msg1) = MeridianMatrixEngine.circulateQiToAcupoint(
            matrix = matrix,
            targetAcupointId = "KHI_HAI",
            qiEnergySpent = 60,
            branch = EastBranch.IMMORTAL_QI
        )

        assertEquals(AcupointState.UNLOCKED, matrixAfterKhiHai.acupoints["KHI_HAI"]?.state)
        assertTrue(msg1.contains("ĐẢ THÔNG HOÀN TOÀN"))

        // Bách Hội ban đầu là LOCKED
        assertEquals(AcupointState.LOCKED, matrixAfterKhiHai.acupoints["BACH_HOI"]?.state)

        // Bơm 120 chân khí (yêu cầu 100) -> Chuyển sang IMPURITY_CLOGGED
        val (matrixAfterBachHoi1, msg2) = MeridianMatrixEngine.circulateQiToAcupoint(
            matrix = matrixAfterKhiHai,
            targetAcupointId = "BACH_HOI",
            qiEnergySpent = 120,
            branch = EastBranch.IMMORTAL_QI
        )
        assertEquals(AcupointState.IMPURITY_CLOGGED, matrixAfterBachHoi1.acupoints["BACH_HOI"]?.state)
        assertTrue(msg2.contains("thanh lọc thành công một phần"))

        // Bơm thêm 60 chân khí -> UNLOCKED hoàn toàn!
        val (matrixAfterBachHoi2, msg3) = MeridianMatrixEngine.circulateQiToAcupoint(
            matrix = matrixAfterBachHoi1,
            targetAcupointId = "BACH_HOI",
            qiEnergySpent = 60,
            branch = EastBranch.IMMORTAL_QI
        )
        assertEquals(AcupointState.UNLOCKED, matrixAfterBachHoi2.acupoints["BACH_HOI"]?.state)
    }

    @Test
    fun testMeridianBonusCalculation() {
        val matrix = MeridianMatrix()
        val (capacity, rate) = MeridianMatrixEngine.calculateTotalMeridianBonus(matrix)

        // Mặc định Đan Điền đã UNLOCKED (50 capacity, 0.15 rate)
        assertTrue("Dung lượng đan điền tối thiểu 50", capacity >= 50)
        assertTrue("Tốc độ hấp thu tối thiểu 0.15", rate >= 0.15f)
    }
}
