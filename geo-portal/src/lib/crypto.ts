import CryptoJS from "crypto-js";
import JSEncrypt from "jsencrypt";

const IV_LEN = 16;
const IV_WORDS = IV_LEN / 4;

/**
 * 网关 lin-crypto 同款加解密（与 sooboo 前端一致）：
 * - 请求体 = base64( IV(16B) || RSA 公钥加密的 AES key(256B) || AES-CBC-PKCS7 密文 )
 * - 响应体 = base64( IV(16B) || AES-CBC-PKCS7 密文 )，AES key 即本次请求生成的 key
 * AES key 为 16 字节（128 位），RSA 为 PKCS1 v1.5（jsencrypt 默认，对应 Java `Cipher.getInstance("RSA")`）。
 */
class CryptoUtils {
  static generateAESKey() {
    return CryptoJS.enc.Utf8.parse(CryptoJS.lib.WordArray.random(8).toString(CryptoJS.enc.Hex));
  }

  static encryptRSA(key: CryptoJS.lib.WordArray) {
    const keyStr = CryptoJS.enc.Utf8.stringify(key);
    const encryptor = new JSEncrypt();
    encryptor.setPublicKey(process.env.NEXT_PUBLIC_SERVER_PUBLIC_KEY ?? "");
    return encryptor.encrypt(keyStr);
  }

  static encryptPayload(data: string) {
    const key = CryptoUtils.generateAESKey();
    const rsaKey = CryptoUtils.encryptRSA(key);
    if (!rsaKey) throw new Error("RSA 加密失败");
    const keyBlock = CryptoJS.enc.Base64.parse(rsaKey);
    const encrypted = CryptoJS.AES.encrypt(data, key, {
      iv: CryptoJS.lib.WordArray.random(IV_LEN),
      mode: CryptoJS.mode.CBC,
      padding: CryptoJS.pad.Pkcs7,
    });
    return {
      key,
      payload: CryptoJS.enc.Base64.stringify(encrypted.iv.clone().concat(keyBlock).concat(encrypted.ciphertext)),
    };
  }

  static decryptAES(data: string, key: CryptoJS.lib.WordArray) {
    const payload = CryptoJS.enc.Base64.parse(data);
    const iv = CryptoJS.lib.WordArray.create(payload.words.slice(0, IV_WORDS), IV_LEN);
    const ciphertext = CryptoJS.lib.WordArray.create(payload.words.slice(IV_WORDS), payload.sigBytes - IV_LEN);
    const decrypted = CryptoJS.AES.decrypt(CryptoJS.lib.CipherParams.create({ ciphertext }), key, {
      iv,
      mode: CryptoJS.mode.CBC,
      padding: CryptoJS.pad.Pkcs7,
    });
    return decrypted.toString(CryptoJS.enc.Utf8);
  }
}

export default CryptoUtils;
