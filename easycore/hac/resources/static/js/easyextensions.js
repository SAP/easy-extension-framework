var repoURL;
var repoBranch;

$(document).ready(function() {
    var token = $("meta[name='_csrf']").attr("content");
    
    repoURL = document.getElementById("repoURL");
    repoBranch = document.getElementById("repoBranch");

	$("#redeployExtn-button").click(function(event) {
        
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
            	location.reload();
            	return true;
            },
            error: hac.global.err
        });
        
    	location.reload();
    });

	$("#redeployBean-button").click(function(event) {
        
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
            	return true;
            },
            error: hac.global.err
        });

	});

	$("#updateConfig-button").click(function(event) {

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
            	return true;
            },
            error: hac.global.err
        });
		
		location.reload();
    	return true;
    });


    var dataTable = $('#result-table').dataTable({
        "processing": true,
        "paging": false,
        "ajax": {
            "url": $('#result-table').attr('data-url'),
            "dataSrc": "",
            "data": function(data) {
                data.uuid = scriptUid;
            }
        },
        "columns": [
            {"data": "node"},
            {"data": "clusterGroupAndHostName"},
            {"data": "executionResult"},
            {"data": "outputText"},
            {"data": "stacktraceText"}
        ]
    });
    setInterval(function() { dataTable.api().ajax.reload();}, 60000);


});
