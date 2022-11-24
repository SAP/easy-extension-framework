jQuery(() => {
  const dataUrl = jQuery('#Extn-List').attr('config-data-url');
  const dataTable = jQuery('#Extn-List').dataTable({
    processing: true,
    paging: false,
    ajax: {
      url: dataUrl,
      dataSrc: '',
      data() {},
    },
    columns: [{ data: 'icon', 
    			render: function(data, type, row) {
						if (data != null) {
        					return '<img src="' + data + '" width="20" />';
        				} else{
							return '<img src="/static/img/easy.svg" width="20" />';
						}
    				} 
    			}, { data: 'name' }, { data: 'description' }, { data: 'version' }, { data: 'id' }],
  });
  window.dt = dataTable;
});
