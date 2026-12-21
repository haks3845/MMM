// 브라우저 뒤로 가기 시 캐시된 페이지 새로고침
window.addEventListener("pageshow", function (event) {
    if (event.persisted) {
        window.location.reload();
    }
});