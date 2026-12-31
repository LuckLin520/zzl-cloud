/** 客服联系方式（人工充值入口），通过 NEXT_PUBLIC_CONTACT_* 环境变量配置 */
export const CONTACT = {
  qq: process.env.NEXT_PUBLIC_CONTACT_QQ ?? "",
  wechat: process.env.NEXT_PUBLIC_CONTACT_WECHAT ?? "",
  email: process.env.NEXT_PUBLIC_CONTACT_EMAIL ?? "",
};
