package io.github.ruamdev.irremote.feature.touchpad.dispatcher

import io.github.ruamdev.irremote.core.model.Brand
import io.github.ruamdev.irremote.core.model.CommandKey
import io.github.ruamdev.irremote.core.model.IrCommand
import io.github.ruamdev.irremote.core.ir.IrTransport
import io.github.ruamdev.irremote.core.repository.IrCodeRepository
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ThrottledIrDispatcherTest {

    private val testDispatcher = StandardTestDispatcher()
    private val testScope = TestScope(testDispatcher)

    private val sentCommands = mutableListOf<CommandKey>()

    private val fakeTransport = object : IrTransport {
        override fun isAvailable() = true
        override fun send(command: IrCommand) { sentCommands += command.key }
        override fun supports(frequency: Int) = true
    }

    private val fakeCommand = IrCommand(CommandKey.NAV_RIGHT, 38000, listOf(9000, 4500))

    private val fakeRepository = object : IrCodeRepository {
        override fun getCommands(brand: Brand, setIndex: Int) = mapOf(CommandKey.NAV_RIGHT to fakeCommand)
        override fun getCommand(brand: Brand, key: CommandKey, setIndex: Int) =
            if (key == CommandKey.NAV_RIGHT) fakeCommand else null
        override fun getSupportedBrands() = listOf(Brand.LG)
        override fun getCodeSetCount(brand: Brand) = 1
    }

    private lateinit var dispatcher: ThrottledIrDispatcher

    @Before
    fun setUp() {
        sentCommands.clear()
        // backgroundScope: jobs ativos aqui não bloqueiam o fim do runTest
        dispatcher = ThrottledIrDispatcher(
            transport  = fakeTransport,
            repository = fakeRepository,
            brand      = Brand.LG,
            scope      = testScope.backgroundScope
        )
    }

    @Test
    fun `start dispatches command repeatedly at interval`() = testScope.runTest {
        dispatcher.start(CommandKey.NAV_RIGHT, intervalMs = 100L)
        advanceTimeBy(350L)
        // t=0: dispatch, t=100: dispatch, t=200: dispatch, t=300: dispatch = 4 dispatches
        assertTrue("Expected >= 3 dispatches, got ${sentCommands.size}", sentCommands.size >= 3)
    }

    @Test
    fun `stop halts dispatching`() = testScope.runTest {
        dispatcher.start(CommandKey.NAV_RIGHT, intervalMs = 100L)
        advanceTimeBy(150L)
        val countAfterStart = sentCommands.size
        dispatcher.stop()
        advanceTimeBy(300L)
        assertEquals("No new dispatches after stop", countAfterStart, sentCommands.size)
    }

    @Test
    fun `second start replaces first`() = testScope.runTest {
        dispatcher.start(CommandKey.NAV_RIGHT, intervalMs = 100L)
        advanceTimeBy(50L)
        sentCommands.clear()
        dispatcher.start(CommandKey.NAV_RIGHT, intervalMs = 200L)
        advanceTimeBy(500L)
        assertTrue("Expected 2-3 dispatches, got ${sentCommands.size}", sentCommands.size in 2..4)
    }

    @Test
    fun `sendOnce dispatches exactly one command`() = testScope.runTest {
        dispatcher.sendOnce(CommandKey.NAV_RIGHT)
        advanceTimeBy(1L)
        assertEquals(1, sentCommands.size)
    }

    @Test
    fun `stop without start is safe`() = testScope.runTest {
        dispatcher.stop()  // não deve lançar exceção
        advanceTimeBy(100L)
        assertEquals(0, sentCommands.size)
    }
}
