package com.chefos.app.ui.screens

import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.chefos.app.data.*
import com.chefos.app.domain.auth.Permission
import com.chefos.app.domain.auth.Role
import com.chefos.app.domain.auth.UserSession
import com.chefos.app.domain.common.Input
import com.chefos.app.ui.components.*
import com.chefos.app.ui.theme.Negative

@Composable
fun TeamScreen(repo: KitchenRepository, auth: AuthRepository, user: UserSession, modifier: Modifier = Modifier) {
    val users = rememberList(repo) { repo.kitchen.observeUsers() }
    val shifts = rememberList(repo) { repo.kitchen.observeShifts() }
    val training = rememberList(repo) { repo.kitchen.observeTraining() }
    val manageUsers = user.can(Permission.MANAGE_USERS)
    val manageLabour = user.can(Permission.MANAGE_LABOUR)
    val canTrain = user.can(Permission.MANAGE_MASTER)
    var addingUser by remember { mutableStateOf(false) }
    var resetting by remember { mutableStateOf<UserEntity?>(null) }
    var toggling by remember { mutableStateOf<UserEntity?>(null) }
    var addingShift by remember { mutableStateOf(false) }
    var deletingShift by remember { mutableStateOf<ShiftEntity?>(null) }
    var addingTraining by remember { mutableStateOf(false) }

    ScreenList(modifier) {
        item { Header("Tim", "${users.count { it.active }} akun aktif") }
        if (manageUsers) {
            item { SectionTitle("Pengguna") }
            item { PrimaryButton("Tambah pengguna") { addingUser = true } }
            items(users, key = { "u${it.id}" }) { account ->
                InfoCard(
                    account.name, listOf(Role.valueOf(account.role).label),
                    badge = if (account.active) "Aktif" else "Nonaktif"
                ) {
                    TextButton(onClick = { resetting = account }) { Text("Reset PIN") }
                    if (account.id != user.userId) TextButton(onClick = { toggling = account }) {
                        Text(if (account.active) "Nonaktifkan" else "Aktifkan")
                    }
                }
            }
        }
        if (manageLabour) {
            item { SectionTitle("Shift dan biaya tenaga kerja") }
            item { PrimaryButton("Catat shift") { addingShift = true } }
            items(shifts.take(30), key = { "s${it.id}" }) { shift ->
                InfoCard(
                    "${shift.personName} • ${Input.displayDate(shift.epochDay)}",
                    listOf("${shift.station} • ${Input.quantity(shift.hours)} jam • ${Input.rupiah(shift.hours * shift.hourlyRateRupiah)}")
                ) { TextButton(onClick = { deletingShift = shift }) { Text("Hapus", color = Negative) } }
            }
        }
        item { SectionTitle("Training") }
        if (canTrain) item { PrimaryButton("Catat training") { addingTraining = true } }
        if (training.isEmpty()) item { EmptyState("Belum ada catatan training.") }
        items(training, key = { "t${it.id}" }) {
            InfoCard(
                "${it.personName} • ${it.topic}",
                listOfNotNull("${Input.displayDate(it.epochDay)} • pelatih ${it.trainer}", it.notes.ifBlank { null })
            )
        }
    }

    if (addingUser) {
        var name by remember { mutableStateOf("") }
        var role by remember { mutableStateOf(Role.STAFF) }
        var pin by remember { mutableStateOf("") }
        FormDialog("Pengguna baru", { addingUser = false }, { auth.createUser(name, role, pin) }) {
            Field(name, { name = it }, "Nama")
            Picker("Peran", Role.entries, role, { it.label }) { role = it }
            FormNote(
                when (role) {
                    Role.STAFF -> "Staf: pekerjaan harian dapur, tanpa data keuangan."
                    Role.CHEF -> "Chef: resep, bahan, pembelian, stok, dan keuangan."
                    Role.ADMIN -> "Admin: akses penuh, termasuk mengelola akun dan backup. Beri hanya ke orang tepercaya."
                }
            )
            Field(pin, { pin = it }, "PIN (6–8 digit)", secret = true)
        }
    }
    resetting?.let { account ->
        var pin by remember { mutableStateOf("") }
        FormDialog("Reset PIN: ${account.name}", { resetting = null }, { auth.setPin(account.id, pin) }) {
            Field(pin, { pin = it }, "PIN baru (6–8 digit)", secret = true)
        }
    }
    toggling?.let { account ->
        ConfirmDialog(
            if (account.active) "Nonaktifkan akun" else "Aktifkan akun", account.name, { toggling = null }
        ) { auth.setActive(account.id, !account.active) }
    }
    if (addingShift) {
        var person by remember { mutableStateOf("") }
        var station by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(Input.date(repo.today())) }
        var hours by remember { mutableStateOf("8") }
        var rate by remember { mutableStateOf("") }
        FormDialog("Shift", { addingShift = false }, {
            repo.addShift(
                person, station, requireNotNull(Input.epochDay(date)) { "Isi tanggal." },
                Input.positive(hours, "Jam"), requireNotNull(rate.toLongOrNull()) { "Isi upah per jam." }
            )
        }) {
            Field(person, { person = it }, "Nama")
            Field(station, { station = it }, "Bagian dapur")
            DateField(date, { date = it }, "Tanggal")
            Field(hours, { hours = it }, "Jam kerja", number = true)
            Field(rate, { rate = it.filter(Char::isDigit) }, "Upah per jam (Rp)", number = true)
        }
    }
    deletingShift?.let { shift ->
        ConfirmDialog("Hapus shift", "${shift.personName} ${Input.displayDate(shift.epochDay)}", { deletingShift = null }, confirmLabel = "Hapus") {
            repo.deleteShift(shift)
        }
    }
    if (addingTraining) {
        var person by remember { mutableStateOf("") }
        var topic by remember { mutableStateOf("") }
        var date by remember { mutableStateOf(Input.date(repo.today())) }
        var notes by remember { mutableStateOf("") }
        FormDialog("Training", { addingTraining = false }, {
            repo.addTraining(person, topic, requireNotNull(Input.epochDay(date)) { "Isi tanggal." }, notes)
        }) {
            Field(person, { person = it }, "Nama peserta")
            Field(topic, { topic = it }, "Materi")
            DateField(date, { date = it }, "Tanggal")
            Field(notes, { notes = it }, "Catatan (opsional)")
        }
    }
}
