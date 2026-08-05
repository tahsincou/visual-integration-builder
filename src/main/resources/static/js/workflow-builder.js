document.addEventListener("DOMContentLoaded", function() {

    const canvas = document.getElementById("drawflow");
    const componentPalette = document.getElementById("component-palette");

    const editor = new Drawflow(canvas);
    editor.start();

    componentPalette.addEventListener("click", function(event) {

        const button = event.target.closest("[data-component-code]");

        if (!button) {
            return;
        }

        const code = button.dataset.componentCode;
        const name = button.dataset.componentName;
        const description = button.dataset.componentDescription;

        const nodeContent = `
            <div class="card border-0">
                <div class="card-body p-2">
                    <div class="fw-semibold text-primary">
                        ${name}
                    </div>

                    <small class="text-body-secondary">
                        ${description}
                    </small>
                </div>
            </div>
        `;

        editor.addNode(
            code,
            1,
            1,
            100,
            100,
            "",
            {},
            nodeContent
        );
    });
	
	
    editor.on("nodeSelected", function(nodeId) {

        const node = editor.getNodeFromId(nodeId);

        const emptyPanel =
            document.getElementById("configuration-empty");

        const authenticationPanel =
            document.getElementById("authentication-configuration");

        emptyPanel.classList.remove("d-none");
        authenticationPanel.classList.add("d-none");

        if (node.name === "authentication") {
            emptyPanel.classList.add("d-none");
            authenticationPanel.classList.remove("d-none");
        }
    });
});