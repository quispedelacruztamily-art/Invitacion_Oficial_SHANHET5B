// PEGA AQUÍ LA URL QUE COPIASTE DE GOOGLE APPS SCRIPT:
const GOOGLE_SCRIPT_URL = "PEGA_AQUI_TU_URL_DE_GOOGLE_APPS_SCRIPT";
const MAX_PARIENTES = 20;

document.addEventListener('DOMContentLoaded', () => {
    // 1. Destellos animados de fondo
    const sparklesContainer = document.getElementById('sparkles-container');
    if (sparklesContainer) {
        for (let i = 0; i < 25; i++) {
            const star = document.createElement('div');
            star.classList.add('sparkle');
            star.innerHTML = '✦';
            star.style.left = Math.random() * 100 + 'vw';
            star.style.top = Math.random() * 100 + 'vh';
            star.style.fontSize = (Math.random() * 14 + 10) + 'px';
            star.style.animationDelay = (Math.random() * 3) + 's';
            sparklesContainer.appendChild(star);
        }
    }

    // 2. Música automática (con desbloqueo en primera interacción y melodía de respaldo)
    const musicBtn = document.getElementById('music-btn');
    const musicIcon = document.getElementById('music-icon');
    const musicText = document.getElementById('music-text');
    const bgMusic = document.getElementById('bg-music');
    let isPlaying = false;
    let synthInterval = null;
    let audioCtx = null;

    function updateMusicUI(playing) {
        isPlaying = playing;
        if (musicIcon) {
            musicIcon.className = playing ? 'fas fa-volume-up' : 'fas fa-volume-mute';
        }
        if (musicText) {
            musicText.textContent = playing ? 'Pausar Música' : 'Activar Música';
        }
    }

    function startFallbackMelody() {
        if (!audioCtx) {
            audioCtx = new (window.AudioContext || window.webkitAudioContext)();
        }
        if (audioCtx.state === 'suspended') {
            audioCtx.resume();
        }
        if (synthInterval) clearInterval(synthInterval);

        const notes = [523.25, 659.25, 783.99, 1046.50, 783.99, 659.25];
        let step = 0;
        synthInterval = setInterval(() => {
            if (!isPlaying) return;
            const osc = audioCtx.createOscillator();
            const gain = audioCtx.createGain();
            osc.type = 'sine';
            osc.frequency.setValueAtTime(notes[step % notes.length], audioCtx.currentTime);
            gain.gain.setValueAtTime(0.05, audioCtx.currentTime);
            gain.gain.exponentialRampToValueAtTime(0.0001, audioCtx.currentTime + 1.2);
            osc.connect(gain);
            gain.connect(audioCtx.destination);
            osc.start();
            osc.stop(audioCtx.currentTime + 1.2);
            step++;
        }, 900);
    }

    function tryAutoPlayMusic() {
        if (!bgMusic) return;
        bgMusic.muted = false;
        const promise = bgMusic.play();
        if (promise !== undefined) {
            promise.then(() => {
                updateMusicUI(true);
            }).catch(() => {
                bgMusic.muted = true;
                bgMusic.play().catch(() => {});
            });
        }
    }

    function unlockAudioOnInteraction() {
        if (!bgMusic) return;
        bgMusic.muted = false;
        bgMusic.play().then(() => {
            updateMusicUI(true);
        }).catch(() => {
            updateMusicUI(true);
            startFallbackMelody();
        });
        window.removeEventListener('pointerdown', unlockAudioOnInteraction);
        window.removeEventListener('keydown', unlockAudioOnInteraction);
        window.removeEventListener('wheel', unlockAudioOnInteraction);
    }

    function stopMusic() {
        if (bgMusic) bgMusic.pause();
        if (synthInterval) clearInterval(synthInterval);
        updateMusicUI(false);
    }

    tryAutoPlayMusic();
    window.addEventListener('pointerdown', unlockAudioOnInteraction, { once: true });
    window.addEventListener('keydown', unlockAudioOnInteraction, { once: true });
    window.addEventListener('wheel', unlockAudioOnInteraction, { once: true });

    if (musicBtn) {
        musicBtn.addEventListener('click', (e) => {
            e.stopPropagation();
            if (!isPlaying) {
                unlockAudioOnInteraction();
            } else {
                stopMusic();
            }
        });
    }

    // 3. Formulario de Confirmación (1 pase por persona + hasta 20 parientes + casilla inferior del estudiante)
    const rsvpModal = document.getElementById('rsvp-modal');
    const openRsvpBtn = document.getElementById('open-rsvp-btn');
    const closeRsvpBtn = document.getElementById('close-rsvp');
    const rsvpForm = document.getElementById('rsvp-form');
    const submitBtn = document.getElementById('submit-btn');
    const successMsg = document.getElementById('success-message');

    const nombresInput = document.getElementById('nombres');
    const apellidosInput = document.getElementById('apellidos');
    const relacionSelect = document.getElementById('relacion');
    const grupoNombres = nombresInput ? nombresInput.closest('.form-group') : null;
    const grupoApellidos = apellidosInput ? apellidosInput.closest('.form-group') : null;

    let parientesContainer = document.getElementById('parientes-container');
    if (!parientesContainer && rsvpForm && relacionSelect) {
        parientesContainer = document.createElement('div');
        parientesContainer.id = 'parientes-container';
        parientesContainer.className = 'hidden';
        parientesContainer.style.cssText = 'margin-top: 12px; padding: 12px; background: #eff6ff; border: 1.5px solid #93c5fd; border-radius: 10px;';
        parientesContainer.innerHTML = `
            <div style="display: flex; justify-content: space-between; align-items: center; margin-bottom: 8px; gap: 8px; flex-wrap: wrap;">
                <strong style="font-size: 0.85rem;">Parientes que asistirán (máx. 20 personas): <span id="parientes-contador">1</span> / 20</strong>
                <button type="button" id="agregar-pariente-btn" style="background: #15439c; color: #fff; border: none; padding: 6px 10px; border-radius: 6px; font-size: 0.8rem; font-weight: 700; cursor: pointer;">+ Agregar persona</button>
            </div>
            <p style="font-size: 0.78rem; color: #1e3a8a; margin-bottom: 10px;">Anota nombres y apellidos de cada persona (cada asistente cuenta como 1 pase).</p>
            <div id="parientes-lista"></div>
            <div style="margin-top: 12px; padding-top: 10px; border-top: 1px dashed #93c5fd;">
                <label for="nombre-estudiante-pariente" style="display: block; font-weight: 700; font-size: 0.85rem; margin-bottom: 4px; color: #0a1f44;">
                    Nombre del estudiante / alumno del que es pariente:
                </label>
                <input type="text" id="nombre-estudiante-pariente" placeholder="Escribe el nombre del estudiante" style="width: 100%; padding: 8px; border: 1.5px solid #93c5fd; border-radius: 6px; font-size: 0.85rem; background: #ffffff;">
            </div>
        `;
        relacionSelect.closest('.form-group').insertAdjacentElement('afterend', parientesContainer);
    }

    const estudianteInput = document.getElementById('nombre-estudiante-pariente');
    const parientesLista = document.getElementById('parientes-lista');
    const agregarParienteBtn = document.getElementById('agregar-pariente-btn');
    const parientesContador = document.getElementById('parientes-contador');

    function actualizarContadorParientes() {
        const total = parientesLista ? parientesLista.querySelectorAll('.pariente-item').length : 0;
        if (parientesContador) parientesContador.textContent = total;
        if (agregarParienteBtn) {
            agregarParienteBtn.disabled = total >= MAX_PARIENTES;
            agregarParienteBtn.textContent = total >= MAX_PARIENTES ? 'Límite de 20 alcanzado' : '+ Agregar persona';
        }
    }

    function renumerarFilasParientes() {
        if (!parientesLista) return;
        const filas = parientesLista.querySelectorAll('.pariente-item');
        filas.forEach((fila, idx) => {
            const nom = fila.querySelector('.pariente-nombres');
            const ape = fila.querySelector('.pariente-apellidos');
            if (nom) nom.placeholder = `Nombres #${idx + 1}`;
            if (ape) ape.placeholder = `Apellidos #${idx + 1}`;
        });
    }

    function crearFilaPariente(numero) {
        const fila = document.createElement('div');
        fila.className = 'pariente-item';
        fila.style.cssText = 'display: grid; grid-template-columns: 1fr 1fr auto; gap: 6px; margin-bottom: 8px; align-items: center;';
        fila.innerHTML = `
            <input type="text" class="pariente-nombres" placeholder="Nombres #${numero}" required style="padding: 8px; border: 1.5px solid #93c5fd; border-radius: 6px; font-size: 0.85rem; background: #ffffff;">
            <input type="text" class="pariente-apellidos" placeholder="Apellidos #${numero}" required style="padding: 8px; border: 1.5px solid #93c5fd; border-radius: 6px; font-size: 0.85rem; background: #ffffff;">
            ${numero > 1 ? '<button type="button" class="quitar-pariente-btn" title="Quitar persona" style="background: #dc2626; color: #fff; border: none; border-radius: 6px; padding: 8px 10px; cursor: pointer; font-weight: 700;">&times;</button>' : '<span style="width: 28px;"></span>'}
        `;

        const btnQuitar = fila.querySelector('.quitar-pariente-btn');
        if (btnQuitar) {
            btnQuitar.addEventListener('click', () => {
                fila.remove();
                renumerarFilasParientes();
                actualizarContadorParientes();
            });
        }
        return fila;
    }

    function alternarModoParientes() {
        if (!relacionSelect || !parientesContainer || !parientesLista) return;
        const esPariente = relacionSelect.value === 'Pariente de la alumna';

        if (esPariente) {
            parientesContainer.classList.remove('hidden');
            if (grupoNombres) grupoNombres.classList.add('hidden');
            if (grupoApellidos) grupoApellidos.classList.add('hidden');
            if (nombresInput) nombresInput.required = false;
            if (apellidosInput) apellidosInput.required = false;
            if (estudianteInput) estudianteInput.required = true;

            if (parientesLista.children.length === 0) {
                parientesLista.appendChild(crearFilaPariente(1));
            }
            actualizarContadorParientes();
        } else {
            parientesContainer.classList.add('hidden');
            if (grupoNombres) grupoNombres.classList.remove('hidden');
            if (grupoApellidos) grupoApellidos.classList.remove('hidden');
            if (nombresInput) nombresInput.required = true;
            if (apellidosInput) apellidosInput.required = true;
            if (estudianteInput) estudianteInput.required = false;
        }
    }

    if (relacionSelect) {
        relacionSelect.addEventListener('change', alternarModoParientes);
    }

    if (agregarParienteBtn && parientesLista) {
        agregarParienteBtn.addEventListener('click', () => {
            const actual = parientesLista.querySelectorAll('.pariente-item').length;
            if (actual < MAX_PARIENTES) {
                parientesLista.appendChild(crearFilaPariente(actual + 1));
                actualizarContadorParientes();
            }
        });
    }

    let localGuests = JSON.parse(localStorage.getItem('shanhet_guests')) || [];

    if (openRsvpBtn && rsvpModal) {
        openRsvpBtn.addEventListener('click', () => {
            rsvpModal.style.display = 'flex';
            if (!isPlaying) unlockAudioOnInteraction();
        });
    }

    if (closeRsvpBtn && rsvpModal) {
        closeRsvpBtn.addEventListener('click', () => {
            rsvpModal.style.display = 'none';
        });
    }

    if (rsvpForm) {
        rsvpForm.addEventListener('submit', async (e) => {
            e.preventDefault();

            const registrosAEnviar = [];
            if (relacionSelect && relacionSelect.value === 'Pariente de la alumna') {
                const nombreEstudiante = estudianteInput ? estudianteInput.value.trim() : '';
                if (!nombreEstudiante) {
                    if (estudianteInput) estudianteInput.focus();
                    return;
                }

                const filas = parientesLista ? parientesLista.querySelectorAll('.pariente-item') : [];
                filas.forEach((fila) => {
                    const nom = fila.querySelector('.pariente-nombres')?.value.trim() || '';
                    const ape = fila.querySelector('.pariente-apellidos')?.value.trim() || '';
                    if (nom && ape) {
                        registrosAEnviar.push({
                            nombres: nom,
                            apellidos: ape,
                            relacion: 'Pariente de la alumna',
                            estudiante: nombreEstudiante,
                            pases: 1
                        });
                    }
                });
            } else {
                registrosAEnviar.push({
                    nombres: nombresInput ? nombresInput.value.trim() : '',
                    apellidos: apellidosInput ? apellidosInput.value.trim() : '',
                    relacion: relacionSelect ? relacionSelect.value : '',
                    estudiante: '-',
                    pases: 1
                });
            }

            if (registrosAEnviar.length === 0) return;

            if (submitBtn) {
                submitBtn.disabled = true;
                submitBtn.textContent = 'Registrando pase(s)...';
            }

            for (const registro of registrosAEnviar) {
                localGuests.push(registro);
                if (GOOGLE_SCRIPT_URL.startsWith('https://')) {
                    try {
                        await fetch(GOOGLE_SCRIPT_URL, {
                            method: 'POST',
                            mode: 'no-cors',
                            headers: { 'Content-Type': 'application/json' },
                            body: JSON.stringify(registro)
                        });
                    } catch (error) {
                        console.error('Error al enviar a Google Sheets:', error);
                    }
                }
            }

            localStorage.setItem('shanhet_guests', JSON.stringify(localGuests));
            rsvpForm.classList.add('hidden');
            if (successMsg) successMsg.classList.remove('hidden');
        });
    }

    // 4. Panel de Administradora
    const adminModal = document.getElementById('admin-modal');
    const adminBtn = document.getElementById('admin-access-btn');
    const closeAdmin = document.getElementById('close-admin');
    const loginBtn = document.getElementById('login-btn');
    const adminLoginDiv = document.getElementById('admin-login');
    const adminDashboard = document.getElementById('admin-dashboard');
    const guestsList = document.getElementById('guests-list');
    const totalCount = document.getElementById('total-count');
    const exportCsvBtn = document.getElementById('export-csv-btn');
    let currentGuestsData = [];

    if (adminBtn && adminModal) {
        adminBtn.addEventListener('click', () => {
            adminModal.style.display = 'flex';
        });
    }

    if (closeAdmin && adminModal) {
        closeAdmin.addEventListener('click', () => {
            adminModal.style.display = 'none';
        });
    }

    function renderTable(lista) {
        if (!guestsList) return;
        guestsList.innerHTML = '';
        if (totalCount) totalCount.textContent = lista.length;

        if (lista.length === 0) {
            guestsList.innerHTML = '<tr><td colspan="6">Aún no hay confirmaciones registradas.</td></tr>';
            return;
        }

        lista.forEach((guest, index) => {
            const tr = document.createElement('tr');
            const estudianteTexto = guest.estudiante || guest.alumna || '-';
            tr.innerHTML = `
                <td>${index + 1}</td>
                <td>${guest.nombres}</td>
                <td>${guest.apellidos}</td>
                <td>${guest.relacion}</td>
                <td>${estudianteTexto}</td>
                <td><strong>1</strong></td>
            `;
            guestsList.appendChild(tr);
        });
    }

    if (loginBtn) {
        loginBtn.addEventListener('click', async () => {
            const passInput = document.getElementById('admin-pass');
            const pass = passInput ? passInput.value : '';
            if (pass !== 'shanhet2026') {
                alert('Contraseña incorrecta');
                return;
            }

            if (adminLoginDiv) adminLoginDiv.classList.add('hidden');
            if (adminDashboard) adminDashboard.classList.remove('hidden');
            if (guestsList) {
                guestsList.innerHTML = '<tr><td colspan="6">Cargando lista oficial...</td></tr>';
            }

            if (GOOGLE_SCRIPT_URL.startsWith('https://')) {
                try {
                    const res = await fetch(GOOGLE_SCRIPT_URL);
                    currentGuestsData = await res.json();
                } catch (e) {
                    currentGuestsData = localGuests;
                }
            } else {
                currentGuestsData = localGuests;
            }

            renderTable(currentGuestsData);
        });
    }

    if (exportCsvBtn) {
        exportCsvBtn.addEventListener('click', () => {
            if (currentGuestsData.length === 0) {
                alert('No hay datos para exportar.');
                return;
            }
            let csv = 'data:text/csv;charset=utf-8,N°,Nombres,Apellidos,Relacion,Estudiante,Pases\n';
            currentGuestsData.forEach((g, i) => {
                const estudianteCsv = g.estudiante || g.alumna || '-';
                csv += `${i + 1},"${g.nombres}","${g.apellidos}","${g.relacion}","${estudianteCsv}",1\n`;
            });
            const link = document.createElement('a');
            link.setAttribute('href', encodeURI(csv));
            link.setAttribute('download', 'Lista_Oficial_SHANHET_5B.csv');
            document.body.appendChild(link);
            link.click();
            document.body.removeChild(link);
        });
    }
});