package id.ombra.pos

import android.os.Looper
import androidx.lifecycle.ViewModelProvider
import java.io.File
import java.time.Duration
import org.junit.Assert.*
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class RestoreFlowTest {
    private fun await(condition: () -> Boolean) {
        repeat(500) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(35))
            if (condition()) return
            Thread.sleep(25)
        }
        fail("Timed out waiting for restore")
    }

    @Test fun importedOutletAndPriorInstallationSurviveReload() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val vm = ViewModelProvider(controller.get())[Register::class.java]
        await { vm.data != null }
        val owner = Staff("Owner", "Owner", "test", ByteArray(32))
        val original = Store(staff = listOf(owner)).put(Item("Teh", "Minuman", 6000))
        vm.edit { original }
        await { vm.data == original }
        vm.login(owner.name)
        val latte = Item("Latte", "Coffee", 18000)
        val cart = Store(staff = listOf(owner)).put(latte).add(latte)
        val source = cart.pay(cart.draft.id, "Cash", 18000).createOutlet("Baru", "Owner")
        val other = source.switchOutlet(source.inactiveOutlets.single().outletId, "Owner")
        val password = "test-202"
        val snap = restore(backup(other, password), password)
        val selected = snap.store.restoreAt(source.outletId)
        val session = vm.session
        vm.task { vm.restoreSnapshot(original, selected, password, session) }
        await { vm.message.isNotEmpty() }
        assertTrue(vm.message, vm.message.contains("1 transaksi"))
        assertTrue(vm.user.isEmpty())
        assertEquals(selected, vm.data)
        vm.load()
        await { !vm.loading }
        assertFalse(vm.loadFailed)
        assertEquals(selected, vm.data)
        val recovery = File(controller.get().filesDir, "recovery.ombra")
        assertEquals(original, restore(recovery.readBytes(), password).store)
        controller.pause().stop().destroy()
    }
}
