package id.ombra.pos

import android.os.Looper
import androidx.lifecycle.ViewModelProvider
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
class SessionGuardTest {
    private fun await(check: () -> Boolean) {
        repeat(150) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMillis(30))
            if (check()) return
            Thread.sleep(20)
        }
        assertTrue("Timed out waiting for Register", check())
    }

    @Test fun staleAsyncMutationCannotRunUnderAnotherEmployee() {
        val controller = Robolectric.buildActivity(MainActivity::class.java).setup()
        val vm = ViewModelProvider(controller.get())[Register::class.java]
        await { vm.data != null }
        val owner = Staff("Owner", "Owner", "owner-test", ByteArray(32))
        val cashier = Staff("Kasir", "Kasir", "cashier-test", ByteArray(32))
        val seeded = Store(staff = listOf(owner, cashier))
        vm.edit { seeded }
        await { vm.data == seeded }
        vm.login(owner.name)
        val old = vm.session
        vm.logout()
        vm.login(cashier.name)
        var invoked = false
        vm.edit({ invoked = true }, expectedSession = old) {
            error("Stale change must not execute")
        }
        await { vm.message.contains("Sesi pegawai berubah") }
        assertFalse(invoked)
        assertEquals(seeded, vm.data)
        vm.edit { it.log(vm.actor, "Uji sesi aktif") }
        await { vm.data?.logs?.firstOrNull()?.event == "Uji sesi aktif" }
        assertEquals(cashier.name, vm.data!!.logs.first().who)
        controller.pause().stop().destroy()
    }
}
