/* Android host for the original GBK Arena Experience scene. */
(() => {
    const sections = [
        {code: 'NORTH', id: 1, color: '#EB5757'}, {code: 'EAST', id: 2, color: '#27AE60'},
        {code: 'SOUTH', id: 3, color: '#9B51E0'}, {code: 'WEST', id: 4, color: '#2F80ED'},
        {code: 'VIP', id: 5, color: '#F2C94C'}, {code: 'VVIP', id: 6, color: '#D4AF37'}
    ];
    const host = document.getElementById('scene');
    let stadium;
    let paused = false;
    let failed = false;
    let frames = 0;
    let previous = 0;
    let slowFrames = 0;

    function updateLoop() {
        if (!stadium) return;
        previous = frames = slowFrames = 0;
        stadium.setRunning(!paused && !document.hidden && !failed);
    }
    window.pauseViewer = () => { paused = true; updateLoop(); };
    window.resumeViewer = () => { paused = false; updateLoop(); };
    document.addEventListener('visibilitychange', updateLoop);
    function fail() {
        failed = true;
        updateLoop();
        window.Android?.viewerFailed();
    }

    try {
        stadium = new GBKStadium(host, {sections, onSelect(code) {
            const section = sections.find(item => item.code === code);
            if (!section || paused || failed) return;
            stadium.setSelected(code);
            stadium.renderer.render(stadium.scene, stadium.camera);
            requestAnimationFrame(() => window.Android?.selectSection(section.id));
        }});
        stadium.renderer.domElement.addEventListener('webglcontextlost', fail);
        const render = stadium.frame;
        stadium.frame = () => {
            render();
            const now = performance.now();
            if (previous && stadium.renderer.getPixelRatio() > 1) {
                if (now - previous > 50) slowFrames++;
                if (++frames >= 90) {
                    if (slowFrames > 75) stadium.renderer.setPixelRatio(Math.max(1, stadium.renderer.getPixelRatio() * 0.8));
                    frames = slowFrames = 0;
                }
            }
            previous = now;
        };
        function preset(name) {
            stadium.setView(name);
            document.querySelectorAll('[data-view]').forEach(b => b.setAttribute('aria-pressed', b.dataset.view === name));
        }
        document.querySelectorAll('[data-view]').forEach(b => b.onclick = () => preset(b.dataset.view));
        document.getElementById('zoom-in').onclick = () => stadium.zoom(0.75);
        document.getElementById('zoom-out').onclick = () => stadium.zoom(1.33);
        function toggle(id, action) {
            const b = document.getElementById(id);
            b.onclick = () => b.setAttribute('aria-pressed', action());
        }
        toggle('rotate', () => stadium.toggleAutoRotate());
        toggle('roof', () => stadium.toggleRoof());
        toggle('colors', () => stadium.toggleCategoryColors());
        document.getElementById('reset').onclick = () => {
            stadium.controls.autoRotate = false;
            document.getElementById('rotate').setAttribute('aria-pressed', 'false');
            stadium.setSelected(null);
            preset('isometric');
        };
        render();
        updateLoop();
        const fitFrame = () => window.Android?.fitFrame(document.body.offsetHeight, document.body.offsetWidth);
        new ResizeObserver(fitFrame).observe(document.body);
        fitFrame();
        host.classList.add('ready');
        window.Android?.viewerReady();
    } catch (error) {
        console.error(error);
        fail();
    }
})();
