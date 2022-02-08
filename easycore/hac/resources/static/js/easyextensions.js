var repoURL;
var repoBranch;

var buttonRedeployExtn = 'Redeploy Extensions';
var buttonReloadBean = 'Reload Beans';
var buttonUpdateConfig = 'Update Configuration';

$(document).ready(function() {
    var token = $("meta[name='_csrf']").attr("content");
    
    repoURL = document.getElementById("repoURL");
    repoBranch = document.getElementById("repoBranch");

    var dataTable = $('#Extn-List').dataTable({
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

	$("#redeployExtn-button").click(function(event) {
        
        $('#redeployExtn-button').attr('disabled', true);
        $('#redeployBean-button').attr('disabled', true);
        
		$('#redeployExtn-button').text(buttonRedeployExtn + '  ').append(hac.global.getSpinnerImg());

        $.ajax({
            type: "POST",
            url: $('#redeployExtn-button').attr('data-url'),
            data: {
            	repoURL: repoURL.value, repoBranch: repoBranch.value
            },
            dataType: 'text',
            headers: {
                'Accept': 'application/json',
                'X-CSRF-TOKEN': token
            },
            success: function(data) {

                $('#redeployExtn-button').attr('disabled', false);
                $('#redeployBean-button').attr('disabled', false);

                hac.global.notify("Redeployed all Easy Extensions.");
                $('#redeployExtn-button').text(buttonRedeployExtn);
                dataTable.api().clear();
                setTimeout(function() {
                    dataTable.api().ajax.reload(function(){
                        $('#spinnerWrapper').hide();
                    });
                }, 800);
            },
            error: hac.global.err
        });
        
    });

	$("#redeployBean-button").click(function(event) {
        $('#redeployExtn-button').attr('disabled', true);
        $('#redeployBean-button').attr('disabled', true);
        
		$('#redeployBean-button').text(buttonReloadBean + '  ').append(hac.global.getSpinnerImg());
        
        $.ajax({
            type: "POST",
            url: $('#redeployBean-button').attr('data-url'),
            data: {
            	repoURL: repoURL.value, repoBranch: repoBranch.value
            },
            dataType: 'text',
            headers: {
                'Accept': 'application/json',
                'X-CSRF-TOKEN': token
            },
            success: function(data) {
                $('#redeployExtn-button').attr('disabled', false);
                $('#redeployBean-button').attr('disabled', false);
                
                hac.global.notify("Reloaded Beans from all Easy Extensions.");
        		$('#redeployBean-button').text(buttonReloadBean);

                dataTable.api().clear();
                setTimeout(function() {
                    dataTable.api().ajax.reload(function(){
                        $('#spinnerWrapper').hide();
                    });
                }, 800);
            },
            error: hac.global.err
        });

	});

	$("#updateConfig-button").click(function(event) {
        $('#redeployExtn-button').attr('disabled', true);
        $('#redeployBean-button').attr('disabled', true);
        
		$('#updateConfig-button').text(buttonUpdateConfig + '  ').append(hac.global.getSpinnerImg());

        $.ajax({
            type: "POST",
            url: $('#updateConfig-button').attr('data-url'),
            data: {
            	repoURL: repoURL.value, repoBranch: repoBranch.value
            },
            dataType: 'text',
            headers: {
                'Accept': 'application/json',
                'X-CSRF-TOKEN': token
            },
            success: function(data) {
                $('#redeployExtn-button').attr('disabled', false);
                $('#redeployBean-button').attr('disabled', false);

                if(data == 'configparam.gitrepo.error')
                {
                    hac.global.error("Could not connect to the Repo. Invalid configuration parameters!");
                    $('#updateConfig-button').text(buttonUpdateConfig);
                    return;
                }
                
                if(data == 'configparam.gitrepo.nochange')
                {
                    hac.global.error("Identified no change in configuration parameters!");
                    $('#updateConfig-button').text(buttonUpdateConfig);
                    return;
                }
                
                hac.global.notify("Updated config params and deployed Easy Extensions.");
        		$('#updateConfig-button').text(buttonUpdateConfig);
                
                dataTable.api().clear();
                setTimeout(function() {
                    dataTable.api().ajax.reload(function(){
                        $('#spinnerWrapper').hide();
                    });
                }, 800);
            },
            error: hac.global.err
        });
		
    });

});
