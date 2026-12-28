import { useState } from 'react';
import { SPRING_BASE_URL } from '../config/apiConfig';

// 참여 가이드 작성을 위한 정적 데이터 그냥 담아둠
const GUIDE_STEPS = [
  {
    step: 'STEP 01',
    title: '참여 조건 및 AMI 확인',
    desc: '한전 고객번호가 있고 원격검침계량기(AMI)가 설치된 가정·소상공인이라면 누구나 신청할 수 있습니다.',
    tip: '한전 파워플래너 앱이나 고객번호 조회로 AMI 보급 여부를 바로 확인할 수 있어요.',
  },
  {
    step: 'STEP 02',
    title: 'DR 사업자(앱) 등록',
    desc: '국민DR 중개 사업자 앱(에너지쉼표 등)에 회원가입 후 한전 고객번호를 연동해 참여를 등록합니다.',
    tip: '한전 슬기로운 전기생활 사이트에서 직접 가입이 필요합니다.',
  },
  {
    step: 'STEP 03',
    title: '발령 알림 수신 및 1시간 감축',
    desc: '전력 수급이 빡빡할 때 발령 알림이 오면, 지정된 1시간 동안 평소보다 전기 사용량을 줄입니다.',
    tip: '에어컨 설정온도 2℃ 올리기, 안 쓰는 조명·대기전력 차단만으로도 충분히 달성됩니다.',
  },
  {
    step: 'STEP 04',
    title: '감축량 정산 및 리워드 수령',
    desc: '최근 사용량(CBL) 대비 실제 줄인 전력량(kWh)만큼 포인트나 현금성 리워드로 적립됩니다.',
    tip: '적립된 포인트는 기프티콘 교환이나 현금 전환 등으로 사용할 수 있습니다.',
  },
];

const CHECKLIST_ITEMS = [
  {
    label: '기준부하(CBL)란?',
    detail: '평소 비슷한 시간대에 내가 쓰던 평균 전력 사용량입니다. 이 기준보다 적게 써야 감축 성공으로 인정됩니다.',
  },
  {
    label: '플러스DR과 무엇이 다른가요?',
    detail: '국민DR은 피크 시간대에 전기를 "줄일 때" 보상받고, 플러스DR은 태양광 등이 남아도는 시간대에 전기를 "늘려 쓸 때" 보상받습니다.',
  },
  {
    label: '실패하면 페널티가 있나요?',
    detail: '가정·소상공인 대상 국민DR은 감축에 실패해도 별도의 위약금이나 페널티가 부과되지 않아 부담 없이 참여할 수 있습니다.',
  },
];

export default function DrGuidePage({ onGoNotice }) {
  const [openFaqIndex, setOpenFaqIndex] = useState(0);

  return (
    <section className="page-container dr-guide-section" aria-label="국민DR 참여 가이드">
      <div className="guide-header">
        <div>
          <span className="guide-eyebrow">초보자도 3분 만에 시작하는 에너지 재테크</span>
          <h2>국민DR(에너지쉼표) 참여 가이드</h2>
          <p>
            전력 거래소가 요청한 시간대에 1시간 동안 전기를 아끼면, 절감한 만큼 현금처럼 쓸 수 있는 보상을 받는 제도입니다.
          </p>
        </div>

        <div className="guide-header-actions">
          <button type="button" className="guide-btn-alarm" onClick={() => { window.location.href = `${SPRING_BASE_URL}/notice/list` }}>
            발령 알람 확인 →
          </button>
        </div>
      </div>

      <div className="guide-steps-grid">
        {GUIDE_STEPS.map((item) => (
          <div key={item.step} className="guide-step-card">
            <span className="guide-step-badge">{item.step}</span>
            <h3 className="guide-step-title">{item.title}</h3>
            <p className="guide-step-desc">{item.desc}</p>
            <div className="guide-step-tip">💡 {item.tip}</div>
          </div>
        ))}
      </div>

      {/* 선택한 리스트만 열리고 나머지는 닫히는 기능 구현 */}
      <div className="guide-faq-box">
        <h3 className="guide-faq-heading">참여 전 꼭 알아두면 좋은 핵심 포인트</h3>
        <div className="guide-faq-list">
          {CHECKLIST_ITEMS.map((faq, idx) => {
            const isOpen = openFaqIndex === idx;
            return (
              <div key={faq.label} className={`guide-faq-item ${isOpen ? 'open' : ''}`}>
                <button
                  type="button"
                  className="guide-faq-question"
                  onClick={() => setOpenFaqIndex(isOpen ? -1 : idx)}
                  aria-expanded={isOpen}
                >
                  <span>{faq.label}</span>
                  <span className="guide-faq-icon">{isOpen ? '−' : '+'}</span>
                </button>
                {isOpen && <p className="guide-faq-answer">{faq.detail}</p>}
              </div>
            );
          })}
        </div>
      </div>
    </section>
  );
}