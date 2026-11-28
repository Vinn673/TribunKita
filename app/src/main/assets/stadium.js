/* Adapted from GBK Arena Experience (1335460), stadium3d.js and stadium-layout.js. */
(function () {
    'use strict';
    const views = {
        isometric: { position: [235, 175, 235], target: [0, 6, 0] },
        aerial: { position: [0, 470, 1], target: [0, 0, 0] },
        sideline: { position: [-102, 36, 0], target: [30, 2, 0] },
        goal: { position: [0, 37, 122], target: [0, 2, -12] }
    };
    const ids = { NORTH: 1, EAST: 2, SOUTH: 3, WEST: 4, VIP: 5, VVIP: 6 };
    const categories = { VVIP: 0xd4af37, VIP: 0xf2c94c, WEST: 0x2f80ed, EAST: 0x27ae60, NORTH: 0xeb5757, SOUTH: 0x9b51e0 };

    function band(inner, low, outer, high) {
        const positions = [], indices = [];
        const segments = 112;
        for (let i = 0; i <= segments; i++) {
            const angle = 360 * i / segments;
            const p = ellipsePoint(angle, inner), q = ellipsePoint(angle, outer);
            positions.push(p.x, low, p.z, q.x, high, q.z);
            if (i < segments) {
                const k = i * 2;
                indices.push(k, k + 2, k + 1, k + 1, k + 2, k + 3);
            }
        }
        const geometry = new THREE.BufferGeometry();
        geometry.setAttribute('position', new THREE.Float32BufferAttribute(positions, 3));
        geometry.setIndex(indices);
        geometry.computeVertexNormals();
        return geometry;
    }

    function mesh(geometry, color, parent) {
        const item = new THREE.Mesh(geometry, new THREE.MeshLambertMaterial({color, side: THREE.DoubleSide}));
        parent.add(item);
        return item;
    }

    function buildField(scene) {
        mesh(band(-GEO.R, -0.08, 122, -0.08), 0x223e2c, scene);
        mesh(band(65, -0.04, 97, -0.04), 0x596174, scene);
        mesh(band(GEO.track.innerD, 0.03, 0, 0.03), 0xad392e, scene);
        mesh(band(-GEO.R, 0.04, GEO.track.innerD, 0.04), 0x387342, scene);
        const lines = [];
        for (let lane = 0; lane <= GEO.track.lanes; lane++) {
            const offset = GEO.track.innerD + lane * GEO.track.laneWidth;
            for (let n = 0; n < 112; n++) {
                const p = ellipsePoint(n * 360 / 112, offset);
                const q = ellipsePoint((n + 1) * 360 / 112, offset);
                lines.push(p.x, 0.06, p.z, q.x, 0.06, q.z);
            }
        }
        const geometry = new THREE.BufferGeometry();
        geometry.setAttribute('position', new THREE.Float32BufferAttribute(lines, 3));
        scene.add(new THREE.LineSegments(geometry, new THREE.LineBasicMaterial({color: 0xf1d4c2})));

        const canvas = document.createElement('canvas');
        canvas.width = 256; canvas.height = 384;
        const field = canvas.getContext('2d');
        for (let stripe = 0; stripe < 16; stripe++) {
            field.fillStyle = stripe % 2 ? '#399849' : '#2f873c';
            field.fillRect(0, stripe * 24, 256, 24);
        }
        field.strokeStyle = '#ffffff'; field.lineWidth = 2;
        field.strokeRect(13, 13, 230, 358);
        field.beginPath(); field.moveTo(13, 192); field.lineTo(243, 192);
        field.moveTo(159, 192); field.arc(128, 192, 31, 0, Math.PI * 2); field.stroke();
        for (const y of [13, 315]) field.strokeRect(60, y, 136, 56);
        for (const y of [13, 352]) field.strokeRect(97, y, 62, 19);
        const texture = new THREE.CanvasTexture(canvas);
        texture.colorSpace = THREE.SRGBColorSpace;
        const pitch = mesh(new THREE.PlaneGeometry(76, 113), 0xffffff, scene);
        pitch.material.map = texture;
        pitch.rotation.x = -Math.PI / 2;
        pitch.position.y = 0.08;
    }

    function buildStands(scene) {
        const surfaces = [];
        const seats = [];
        const tiers = [GEO.lower, GEO.upper];
        for (const tier of tiers) {
            surfaces.push(mesh(band(tier.d0, tier.h0, tier.d1, tier.h1), 0x8c93a3, scene));
            mesh(band(tier.d0, tier === GEO.lower ? 0 : GEO.lower.h1, tier.d0, tier.h0), 0xd8dbe1, scene);
            const rows = tier === GEO.lower ? 8 : 9;
            for (let row = 0; row < rows; row++) {
                const fraction = (row + 0.5) / rows;
                const offset = THREE.MathUtils.lerp(tier.d0, tier.d1, fraction);
                const y = THREE.MathUtils.lerp(tier.h0, tier.h1, fraction);
                for (let column = 0; column < 168; column++) {
                    if (column % 7 === 0) continue;
                    const angle = column * 360 / 168;
                    const point = ellipsePoint(angle, offset);
                    const normal = ovalNormal(angle, offset);
                    const zone = classifyPoint(point.x, y, point.z);
                    const red = fraction < 0.55 + 0.22 * Math.sin(angle * Math.PI / 45 + (tier === GEO.lower ? 0 : 1.7));
                    seats.push({point, normal, y, zone, real: red ? 0xa80a22 : 0xf1f2f6});
                }
            }
        }
        mesh(band(GEO.lower.d1, GEO.lower.h1, GEO.upper.d0, GEO.lower.h1), 0xb4b9c3, scene);
        mesh(band(GEO.upper.d1, 0, GEO.facade.d, GEO.facade.h), 0x626d83, scene);
        const instances = new THREE.InstancedMesh(new THREE.BoxGeometry(1.6, 1.2, 1.1), new THREE.MeshLambertMaterial(), seats.length);
        const transform = new THREE.Object3D();
        seats.forEach(({point, normal, y}, index) => {
            transform.position.set(point.x, y + 0.75, point.z);
            transform.rotation.y = Math.atan2(normal.nx, normal.nz);
            transform.updateMatrix();
            instances.setMatrixAt(index, transform.matrix);
        });
        scene.add(instances);
        return {
            surfaces,
            colorize(enabled) {
                const color = new THREE.Color();
                seats.forEach((seat, index) => instances.setColorAt(index, color.setHex(enabled ? categories[seat.zone] : seat.real)));
                instances.instanceColor.needsUpdate = true;
            }
        };
    }

    function buildEnvironment(scene, roof) {
        const r = GEO.roof;
        mesh(band(r.dIn, r.hIn, r.dOut, r.hOut), 0xe6e9f1, roof);
        mesh(band(r.dIn, r.hIn - 3, r.dIn, r.hIn), 0x9caac3, roof);
        mesh(band(r.dOut, r.hOut - 3, r.dOut, r.hOut), 0xa5adc1, roof);
        const trim = mesh(band(r.dIn + 1, r.hIn - 2.8, r.dIn + 1, r.hIn - 1.9), 0xffffff, roof);
        trim.material.emissive.setHex(0xb3ccff);
        const count = 48;
        const trees = new THREE.InstancedMesh(new THREE.IcosahedronGeometry(4, 0), new THREE.MeshLambertMaterial({color: 0x306440}), count);
        const trunks = new THREE.InstancedMesh(new THREE.CylinderGeometry(0.55, 0.8, 5, 6), new THREE.MeshLambertMaterial({color: 0x514135}), count);
        const transform = new THREE.Object3D();
        for (let i = 0; i < count; i++) {
            const p = ellipsePoint(i * 360 / count, 103 + (i % 3) * 4);
            transform.position.set(p.x, 2.5, p.z); transform.updateMatrix(); trunks.setMatrixAt(i, transform.matrix);
            transform.position.y = 7; transform.updateMatrix(); trees.setMatrixAt(i, transform.matrix);
        }
        scene.add(trees, trunks);
        for (const angle of [43, 137, 223, 317]) {
            const p = ellipsePoint(angle, 80);
            mesh(new THREE.CylinderGeometry(0.6, 1.25, 60, 8), 0xa6afc4, scene).position.set(p.x, 30, p.z);
            const lamp = mesh(new THREE.BoxGeometry(12, 4, 3), 0xffffff, scene);
            lamp.position.set(p.x, 60, p.z);
            lamp.rotation.y = Math.atan2(p.x, p.z);
            lamp.material.emissive.setHex(0xd0ddff);
        }
    }

    function start() {
        const container = document.getElementById('scene');
        const renderer = new THREE.WebGLRenderer({antialias: true});
        renderer.setPixelRatio(Math.min(window.devicePixelRatio || 1, 1.35));
        container.appendChild(renderer.domElement);
        const scene = new THREE.Scene();
        scene.background = new THREE.Color(0x060a16);
        scene.add(new THREE.HemisphereLight(0xe7edff, 0x59657a, 1.9));
        const floodlight = new THREE.DirectionalLight(0xfff3df, 2.05);
        floodlight.position.set(-120, 190, 80);
        scene.add(floodlight);
        const camera = new THREE.PerspectiveCamera(48, 1, 1, 1600);
        const roof = new THREE.Group();
        scene.add(roof);
        buildField(scene);
        const stands = buildStands(scene);
        buildEnvironment(scene, roof);
        stands.colorize(false);

        const target = new THREE.Vector3(), orbit = new THREE.Spherical();
        const pointers = new Map();
        const canvas = renderer.domElement;
        let running = true, frame = 0, origin, moved, pinch = 0;
        function draw() {
            if (!running || frame) return;
            frame = requestAnimationFrame(() => {
                frame = 0;
                camera.position.setFromSpherical(orbit).add(target);
                camera.lookAt(target);
                renderer.render(scene, camera);
            });
        }
        function setView(name) {
            const view = views[name];
            target.fromArray(view.target);
            orbit.setFromVector3(new THREE.Vector3().fromArray(view.position).sub(target));
            if (container.clientWidth < container.clientHeight && (name === 'isometric' || name === 'aerial')) {
                orbit.radius *= 1.2;
            }
            document.querySelectorAll('[data-view]').forEach(button => button.setAttribute('aria-pressed', String(button.dataset.view === name)));
            draw();
        }
        function zoom(factor) {
            orbit.radius = THREE.MathUtils.clamp(orbit.radius * factor, 28, 780);
            draw();
        }
        function resize() {
            const width = Math.max(1, container.clientWidth), height = Math.max(1, container.clientHeight);
            renderer.setSize(width, height, false);
            camera.aspect = width / height;
            camera.updateProjectionMatrix();
            draw();
        }
        function select(event) {
            const rect = canvas.getBoundingClientRect();
            const coordinates = new THREE.Vector2(2 * (event.clientX - rect.left) / rect.width - 1, 1 - 2 * (event.clientY - rect.top) / rect.height);
            const ray = new THREE.Raycaster();
            ray.setFromCamera(coordinates, camera);
            const hit = ray.intersectObjects(stands.surfaces)[0];
            const cover = roof.visible ? ray.intersectObjects(roof.children)[0] : null;
            if (hit && (!cover || hit.distance < cover.distance)) {
                const p = hit.point;
                Android.selectSection(ids[classifyPoint(p.x, p.y, p.z)]);
            }
        }
        canvas.addEventListener('pointerdown', event => {
            canvas.setPointerCapture(event.pointerId);
            pointers.set(event.pointerId, [event.clientX, event.clientY]);
            if (pointers.size === 1) { origin = [event.clientX, event.clientY]; moved = false; }
            else { moved = true; pinch = 0; }
        });
        canvas.addEventListener('pointermove', event => {
            const previous = pointers.get(event.pointerId);
            if (!previous) return;
            const x = event.clientX, y = event.clientY;
            pointers.set(event.pointerId, [x, y]);
            if (pointers.size === 1) {
                if (Math.hypot(x - origin[0], y - origin[1]) > 6) moved = true;
                if (!moved) return;
                orbit.theta -= (x - previous[0]) * 0.009;
                orbit.phi = THREE.MathUtils.clamp(orbit.phi - (y - previous[1]) * 0.009, 0.002, 1.55);
                draw();
            } else if (pointers.size === 2) {
                const [a, b] = Array.from(pointers.values());
                const distance = Math.hypot(a[0] - b[0], a[1] - b[1]);
                if (pinch && distance) zoom(pinch / distance);
                pinch = distance;
            }
        });
        canvas.addEventListener('pointerup', event => {
            if (!moved && pointers.size === 1 && pointers.has(event.pointerId)) select(event);
            pointers.delete(event.pointerId); pinch = 0;
        });
        canvas.addEventListener('pointercancel', event => { pointers.delete(event.pointerId); moved = true; pinch = 0; });
        canvas.addEventListener('webglcontextlost', event => { event.preventDefault(); Android.viewerFailed(); });
        const roofButton = document.getElementById('roof');
        const colorsButton = document.getElementById('colors');
        function setRoof(visible) {
            roof.visible = visible; roofButton.setAttribute('aria-pressed', String(visible)); draw();
        }
        function setColors(enabled) {
            stands.colorize(enabled); colorsButton.setAttribute('aria-pressed', String(enabled)); draw();
        }
        document.querySelectorAll('[data-view]').forEach(button => button.onclick = () => setView(button.dataset.view));
        document.getElementById('zoom-in').onclick = () => zoom(0.8);
        document.getElementById('zoom-out').onclick = () => zoom(1.25);
        document.getElementById('reset').onclick = () => { setView('isometric'); setRoof(true); setColors(false); };
        roofButton.onclick = () => setRoof(!roof.visible);
        colorsButton.onclick = () => setColors(colorsButton.getAttribute('aria-pressed') !== 'true');
        window.addEventListener('resize', resize);
        window.pauseViewer = () => { running = false; cancelAnimationFrame(frame); frame = 0; pointers.clear(); };
        window.resumeViewer = () => { running = true; draw(); };
        setView('isometric');
        resize();
        Android.viewerReady();
    }

    try { start(); } catch (error) { console.error(error); Android.viewerFailed(); }
})();
