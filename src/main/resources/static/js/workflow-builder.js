document.addEventListener("DOMContentLoaded", function() {

    const canvas = document.getElementById("drawflow");
    const componentPalette = document.getElementById("component-palette");

    const editor = new Drawflow(canvas);
    editor.start();
	
    const selectedConfigurationElement =
        document.getElementById(
            "selected-configuration-panel"
        );

    if (selectedConfigurationElement) {

        const selectedConfiguration =
            selectedConfigurationElement.value;

        if (selectedConfiguration) {

            const emptyPanel =
                document.getElementById(
                    "configuration-empty"
                );

            const selectedPanel =
                document.getElementById(
                    selectedConfiguration
                    + "-configuration"
                );

            if (selectedPanel) {
                emptyPanel.classList.add("d-none");
                selectedPanel.classList.remove("d-none");
            }
        }
    }
	
    const savedWorkflowElement =
        document.getElementById("saved-workflow-json");

    if (savedWorkflowElement) {

        const savedWorkflowJson =
            savedWorkflowElement.textContent.trim();

        if (savedWorkflowJson) {
            editor.import(
                JSON.parse(savedWorkflowJson)
            );
        }
    }
	const workflowSaveForm =
	    document.getElementById("workflow-save-form");

	const workflowJsonInput =
	    document.getElementById("workflow-json");

	workflowSaveForm.addEventListener("submit", function () {

	    workflowJsonInput.value =
	        JSON.stringify(editor.export());
	});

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

        const configurationPanels =
            document.querySelectorAll(
                "[data-configuration-panel]"
            );

        configurationPanels.forEach(function(panel) {
            panel.classList.add("d-none");
        });

        const selectedPanel =
            document.getElementById(
                node.name + "-configuration"
            );

        if (selectedPanel) {
            emptyPanel.classList.add("d-none");
            selectedPanel.classList.remove("d-none");
            return;
        }

        emptyPanel.classList.remove("d-none");
    });
});