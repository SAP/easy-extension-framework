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
            	location.reload();
            	return true;
            },
            error: hac.global.err
        });

    	location.reload();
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
            	location.reload();
            	return true;
            },
            error: hac.global.err
        });
		
		location.reload();
    });



});
