import { createViewer } from "./viewer/index.js";

const signal = (status) => console.info(`EnigmaRoom:${status}`);

try {
    const parameters = new URLSearchParams(location.search);
    const extension = parameters.get("scan");
    const imported = extension === "ply" || extension === "sog";
    const sampleSettings = "./sample/settings.json";
    let settings = sampleSettings;
    if (imported) {
        settings = await (await fetch(sampleSettings)).json();
        settings.cameras = [];
        const camera = parameters.get("camera")?.split(",").map(Number);
        if (camera?.length === 7 && camera.every(Number.isFinite)) {
            settings.cameras = [{
                initial: { position: camera.slice(0, 3), target: camera.slice(3, 6), fov: camera[6] },
            }];
        }
    }
    const viewer = await createViewer({
        container: document.getElementById("room"),
        settings,
        contentUrl: imported ? `./imported.${extension}` : "./sample/meta.json",
        collisionUrl: imported ? null : "./sample/scene.voxel.json",
        renderer: "webgl",
        ui: false,
    });

    const enterRoom = () => {
        if (!viewer.state.loaded) return;
        const mode = viewer.state.walkAllowed ? "walk" : "fly";
        if (viewer.state.cameraMode !== mode) viewer.state.cameraMode = mode;
        signal(mode);
    };

    window.enigmaRoom = {
        move(x, forward) {
            if (viewer.state.loaded) viewer.setMoveInput(x, forward);
        },
        reset() {
            if (viewer.state.loaded) viewer.resetCamera();
        },
    };

    viewer.events.on("loaded:changed", enterRoom);
    viewer.events.on("walkAllowed:changed", enterRoom);
    viewer.app.assets.on("error", (_error, asset) => {
        if (asset?.type === "gsplat") signal("failed");
    });
    enterRoom();
} catch (error) {
    console.error("Room viewer could not start", error);
    signal("failed");
}
