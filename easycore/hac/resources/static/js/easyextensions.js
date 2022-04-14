
const enableAuthForm = function(enable) {
    const userId = document.querySelector("#userId");
    const secret = document.querySelector("#secret");

    userId.disabled = !enable;
    secret.disabled = !enable;

    if (!enable) {
        userId.value = "";
        secret.value = "";
    }
}

$(document).ready(function() {
    const authCheck = document.querySelector("#add-authentication");
    authCheck.addEventListener("change", function() {
        enableAuthForm(this.checked);
    });

    const dataTable = $('#Extn-List').dataTable({
        "processing": true,
        "paging": false,
        "ajax": {
            "url": $('#Extn-List').attr('config-data-url'),
            "dataSrc": "",
            "data": function(data) {
            }
        },
        "columns": [
            {"data": "name"},
            {"data": "version"},
            {"data": "init"}
        ]
    });

    const vbt = document.querySelector("#validate-button");
    vbt.addEventListener("click", function(e) {
        const f = document.querySelector("#gitDetails");
        const actionUrl = this.getAttribute('data-url');
        fetch(actionUrl, {
			method: f.method,
			body: new FormData(f),
        }).then(async res => {
			const data = await res.text();

			if (!res.ok) {
                const error = data || res.status;
                return Promise.reject(error);
			}
            if (data == 'DONE') {
                hac.global.notify("Git settings are valid.");
            } else {
                hac.global.error("Error in Git settings " + data, 2000);
            }
        }).catch((error) => {
            console.error(error);
            hac.global.error("Error in communication with server", 2000);
        });
    });

    const rdEBtn = document.querySelector("#redeployExtn-button");
    rdEBtn.addEventListener("click", function(event) {
        const f = document.querySelector("#gitDetails");
        const actionUrl = f.getAttribute('redeploy-ext-url');

        fetch(actionUrl, {
			method: f.method,
			body: new FormData(f),
        }).then(async res => {
			const data = await res.text();

			if (!res.ok) {
                const error = data || res.status;
                return Promise.reject(error);
			}
            if (data == 'configparam.redeploy.ext.error') {
                hac.global.error("Error in redeploying extensions", 1000);
            }
            if (data == 'configparam.redeploy.ext.event.success') {
                hac.global.notify("Redeploying Extensions successfull.");
            }
            dataTable.api().clear();
            setTimeout(function() {
                dataTable.api().ajax.reload(function(){
                    $('#spinnerWrapper').hide();
                });
            }, 800);
        }).catch((error) => {
            console.error(error);
            hac.global.error("Error in communication with server", 1000);
        });
    });

    const rdBBtn = document.querySelector("#redeployBean-button");
    rdBBtn.addEventListener("click", function(event) {
        const f = document.querySelector("#gitDetails");
        const actionUrl = f.getAttribute('redeploy-bean-url');
        
        fetch(actionUrl, {
			method: f.method,
			body: new FormData(f),
        }).then(async res => {
			const data = await res.text();

			if (!res.ok) {
                const error = data || res.status;
                return Promise.reject(error);
			}
            if (data == 'configparam.redeploy.beans.error') {
                hac.global.error("Error in redeploying beans", 1000);
            }
            if (data == 'configparam.redeploy.beans.event.success') {
                hac.global.notify("Redeploying Easy Beans successfull.");
            }
            dataTable.api().clear();
            setTimeout(function() {
                dataTable.api().ajax.reload(function(){
                    $('#spinnerWrapper').hide();
                });
            }, 800);
        }).catch((error) => {
            console.error(error);
            hac.global.error("Error in communication with server", 1000);
        });
    });

	const updBtn = document.querySelector("#updateConfig-button");
	updBtn.addEventListener("click", function(event) {
        
        const f = document.querySelector("#gitDetails");
        event.preventDefault();
        const oldTxt = updBtn.textContent;
        console.log(f);
        updBtn.textContent = oldTxt + '  ' + hac.global.getSpinnerImg();

		fetch(f.action, {
			method: f.method,
			body: new FormData(f),
		}).then(async res => {
			const data = await res.text();

			if (!res.ok) {
                const error = data || res.status;
                return Promise.reject(error);
			}
            if(data == 'configparam.gitrepo.error') {
                hac.global.error("Could not connect to the Repo. Invalid configuration parameters! Click 'Validate' first");
                return;
            }
            if(data == 'configparam.gitrepo.nochange') {
                hac.global.error("No change in configuration parameters!");
                return;
            }
            if(data == 'configparam.gitrepo.update.success') {
                hac.global.notify("Updated config params and Easy Extensions deployed.");
            }
            dataTable.api().clear();
		}).catch((error) => {
            console.error(error);
			hac.global.error("Error in communication with server", 1000);
		});
        updBtn.textContent = oldTxt;
    });
});
