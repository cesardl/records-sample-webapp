let updateUrl = "app/registration/update";

function setUpdateForm(element) {
    let releaseDate = $("#record-releaseDate-" + element).text();
    let created = $("#record-created-" + element).text();
    let modified = $("#record-modified-" + element).text();

    let trElement = document.getElementById(element);

    document.recordForm.id.value = element;
    document.recordForm.title.value = trElement.children[0].textContent;
    $('#releaseDate').val(releaseDate);
    $('#releaseDate-div').datepicker('update');
    document.recordForm.artistId.value = trElement.children[2].textContent;
    document.recordForm.labelId.value = trElement.children[3].textContent;
    $('#created').val(created);
    $('#created-div').datepicker('update');
    $('#modified').val(modified);
    $('#modified-div').datepicker('update');
    document.recordForm.deleteRecord.disabled = false;
    document.recordForm.action = projectUrl + updateUrl;
}
